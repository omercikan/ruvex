"""
Integration tests against the REAL Java Ruvex Server.
Portable and configurable via environment variables and standard paths.
"""

import os
import shutil
import socket
import subprocess
import time
import unittest
from pathlib import Path
from typing import Optional, Set

from ruvex import RuvexClient, RuvexCommandError, RuvexConnectionError
from ruvex.models import Command


def is_port_open(host: str, port: int) -> bool:
    try:
        with socket.create_connection((host, port), timeout=0.5):
            return True
    except (socket.error, OSError):
        return False


def is_real_ruvex_server(host: str, port: int) -> bool:
    """
    Verifies that the service on host:port is genuinely a Ruvex Server
    by executing a PING command over the Ruvex length-prefixed protocol.
    """
    try:
        client = RuvexClient(host, port, timeout=1.0)
        try:
            return client.ping() == "PONG"
        finally:
            client.close()
    except Exception:
        return False


def find_java_26_executable() -> Optional[str]:
    """
    Attempts to locate a Java 26+ executable dynamically without user-specific paths.
    Checks:
      1. RUVEX_JAVA_BIN environment variable
      2. JAVA_HOME environment variable
      3. System PATH (via shutil.which)
      4. Standard user JDK directories under Path.home() / '.jdks'
    """
    # 1. Explicit env var
    env_bin = os.environ.get("RUVEX_JAVA_BIN")
    if env_bin and Path(env_bin).is_file():
        return env_bin

    executable_name = "java.exe" if os.name == "nt" else "java"

    # 2. JAVA_HOME
    java_home = os.environ.get("JAVA_HOME")
    if java_home:
        candidate = Path(java_home) / "bin" / executable_name
        if candidate.is_file():
            return str(candidate)

    # 3. System PATH
    which_java = shutil.which("java")
    if which_java:
        try:
            out = subprocess.check_output([which_java, "-version"], stderr=subprocess.STDOUT, text=True)
            if "version \"26" in out or "build 26" in out:
                return which_java
        except Exception:
            pass

    # 4. Search in user's .jdks directory dynamically using Path.home()
    user_jdks = Path.home() / ".jdks"
    if user_jdks.is_dir():
        for jdk_path in user_jdks.glob("*26*"):
            candidate = jdk_path / "bin" / executable_name
            if candidate.is_file():
                return str(candidate)

    return None


class TestRealRuvexServerIntegration(unittest.TestCase):
    """
    Integration tests running against the real Java RuvexServerApplication.
    Dynamically launches the server if not already running on RUVEX_SERVER_PORT.
    """

    server_process: Optional[subprocess.Popen] = None
    host: str = os.environ.get("RUVEX_SERVER_HOST", "localhost")
    port: int = int(os.environ.get("RUVEX_SERVER_PORT", "6379"))
    created_keys: Set[str] = set()

    @classmethod
    def setUpClass(cls):
        # 1. If a verified Ruvex Server is already running on the target port, use it!
        if is_port_open(cls.host, cls.port):
            if is_real_ruvex_server(cls.host, cls.port):
                return
            else:
                raise unittest.SkipTest(
                    f"Port {cls.port} is open but does not appear to be a genuine Ruvex Server. "
                    "Skipping real server integration tests to prevent interference."
                )

        # 2. If auto-start is disabled via env var, skip test
        if os.environ.get("RUVEX_AUTO_START_SERVER", "1").lower() in ("0", "false", "no"):
            raise unittest.SkipTest(
                f"Ruvex Server not running on {cls.host}:{cls.port} and auto-start is disabled."
            )

        # 3. Locate Java 26
        java_bin = find_java_26_executable()
        if not java_bin:
            raise unittest.SkipTest(
                "Real Ruvex Server is not running and Java 26 binary could not be located. "
                "Set JAVA_HOME or RUVEX_JAVA_BIN to enable real server integration testing."
            )

        # 4. Resolve repository root and Maven dependencies dynamically
        repo_root = Path(__file__).resolve().parent.parent.parent.parent
        m2_repo = Path(os.environ.get("M2_REPO", Path.home() / ".m2" / "repository"))

        jackson_jars = [
            m2_repo / "com/fasterxml/jackson/core/jackson-databind/2.20.1/jackson-databind-2.20.1.jar",
            m2_repo / "com/fasterxml/jackson/core/jackson-core/2.20.1/jackson-core-2.20.1.jar",
            m2_repo / "com/fasterxml/jackson/core/jackson-annotations/2.20/jackson-annotations-2.20.jar",
        ]

        server_classes = repo_root / "ruvex-server" / "target" / "classes"
        core_classes = repo_root / "ruvex-core" / "target" / "classes"
        protocol_classes = repo_root / "ruvex-protocol" / "target" / "classes"

        if not (server_classes.is_dir() and core_classes.is_dir() and protocol_classes.is_dir()):
            raise unittest.SkipTest(
                "Ruvex Maven target classes not found. Run 'mvn compile' to build classes first."
            )

        for jar in jackson_jars:
            if not jar.is_file():
                raise unittest.SkipTest(f"Required dependency jar not found: {jar}")

        sep = ";" if os.name == "nt" else ":"
        classpath = sep.join([
            str(server_classes),
            str(core_classes),
            str(protocol_classes),
            *[str(j) for j in jackson_jars],
        ])

        # 5. Launch the RuvexServerApplication process
        cmd = [java_bin, "-cp", classpath, "RuvexServerApplication"]
        try:
            cls.server_process = subprocess.Popen(
                cmd,
                cwd=str(repo_root),
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
            )
        except OSError as e:
            raise unittest.SkipTest(f"Failed to launch Ruvex Server process: {e}")

        # 6. Wait and verify server startup
        for _ in range(50):
            if is_port_open(cls.host, cls.port) and is_real_ruvex_server(cls.host, cls.port):
                break
            time.sleep(0.1)
        else:
            cls.tearDownClass()
            raise unittest.SkipTest("Ruvex Server process started but failed to respond to PING within 5s.")

    @classmethod
    def tearDownClass(cls):
        # Stop launched server process
        if cls.server_process is not None:
            try:
                cls.server_process.terminate()
                cls.server_process.wait(timeout=2.0)
            except Exception:
                try:
                    cls.server_process.kill()
                except Exception:
                    pass
            finally:
                cls.server_process = None

    def setUp(self):
        self.client = RuvexClient(self.host, self.port)
        self._test_keys = []

    def tearDown(self):
        # Clean up any test keys created during this test
        for key in self._test_keys:
            try:
                self.client.delete(key)
            except Exception:
                pass
        self.client.close()

    def _set_test_key(self, key: str, value: str) -> None:
        """Helper to track created keys for automated cleanup."""
        self._test_keys.append(key)
        self.client.set(key, value)

    # -------------------------------------------------------------------------
    # 1. PING Scenario
    # -------------------------------------------------------------------------
    def test_real_server_ping(self):
        pong = self.client.ping()
        self.assertEqual(pong, "PONG")

    # -------------------------------------------------------------------------
    # 2. SET / GET Scenario
    # -------------------------------------------------------------------------
    def test_real_server_set_and_get(self):
        key = f"test:user:{time.time()}"
        self._set_test_key(key, "Alice")
        val = self.client.get(key)
        self.assertEqual(val, "Alice")

        # Non-existent key returns None
        self.assertIsNone(self.client.get("test:user:nonexistent_99999"))

    # -------------------------------------------------------------------------
    # 3. SET / GET with Whitespace Behavior
    # -------------------------------------------------------------------------
    def test_real_server_whitespace_behavior(self):
        # Inner spaces must be preserved
        key_inner = f"test:ws:inner:{time.time()}"
        self._set_test_key(key_inner, "Hello Beautiful World")
        self.assertEqual(self.client.get(key_inner), "Hello Beautiful World")

        # Leading and trailing spaces are trimmed by the server's SetCommandHandler
        key_trimmed = f"test:ws:trimmed:{time.time()}"
        self._set_test_key(key_trimmed, "   leading and trailing spaces   ")
        val_trimmed = self.client.get(key_trimmed)
        self.assertEqual(val_trimmed, "leading and trailing spaces")

    # -------------------------------------------------------------------------
    # 4. EXISTS Scenario
    # -------------------------------------------------------------------------
    def test_real_server_exists(self):
        key = f"test:exists:key:{time.time()}"
        self._set_test_key(key, "something")
        self.assertTrue(self.client.exists(key))
        self.assertFalse(self.client.exists(f"{key}_missing"))

    # -------------------------------------------------------------------------
    # 5. DEL Scenario
    # -------------------------------------------------------------------------
    def test_real_server_delete(self):
        key = f"test:del:key:{time.time()}"
        self._set_test_key(key, "val")
        self.assertTrue(self.client.exists(key))

        # First deletion -> True (1)
        self.assertTrue(self.client.delete(key))
        self.assertFalse(self.client.exists(key))
        self.assertIsNone(self.client.get(key))

        # Second deletion -> False (0)
        self.assertFalse(self.client.delete(key))

    # -------------------------------------------------------------------------
    # 6. DBSIZE Scenario
    # -------------------------------------------------------------------------
    def test_real_server_dbsize(self):
        initial_size = self.client.dbsize()
        self.assertIsInstance(initial_size, int)

        key1 = f"test:dbsize:{time.time()}_1"
        key2 = f"test:dbsize:{time.time()}_2"

        self._set_test_key(key1, "v1")
        self._set_test_key(key2, "v2")

        new_size = self.client.dbsize()
        self.assertEqual(new_size, initial_size + 2)

        self.client.delete(key1)
        self.client.delete(key2)
        self.assertEqual(self.client.dbsize(), initial_size)

    # -------------------------------------------------------------------------
    # 7. EXPIRE Scenario
    # -------------------------------------------------------------------------
    def test_real_server_expire(self):
        key = f"test:expire:key:{time.time()}"
        self._set_test_key(key, "temporary_val")

        # Positive TTL
        self.assertTrue(self.client.expire(key, 60))

        # Non-existent key
        self.assertFalse(self.client.expire(f"{key}_not_found", 60))

        # Non-positive expiration returns False per server logic
        self.assertFalse(self.client.expire(key, -10))

    # -------------------------------------------------------------------------
    # 8. TTL Scenario
    # -------------------------------------------------------------------------
    def test_real_server_ttl(self):
        key = f"test:ttl:key:{time.time()}"
        self._set_test_key(key, "val")

        # Key without TTL returns -1
        self.assertEqual(self.client.ttl(key), -1)

        # After EXPIRE, TTL returns positive remaining seconds
        self.client.expire(key, 120)
        remaining = self.client.ttl(key)
        self.assertGreater(remaining, 0)
        self.assertLessEqual(remaining, 120)

        # Non-existent key returns -2
        self.assertEqual(self.client.ttl(f"{key}_missing_xyz"), -2)

    # -------------------------------------------------------------------------
    # 9. PERSIST Scenario
    # -------------------------------------------------------------------------
    def test_real_server_persist(self):
        key = f"test:persist:key:{time.time()}"
        self._set_test_key(key, "will_persist")
        self.client.expire(key, 100)
        self.assertGreater(self.client.ttl(key), 0)

        # Persist removes expiration and resets TTL to -1
        self.assertTrue(self.client.persist(key))
        self.assertEqual(self.client.ttl(key), -1)

        # Persisting an already persistent key returns False
        self.assertFalse(self.client.persist(key))

        # Persisting a non-existent key returns False
        self.assertFalse(self.client.persist(f"{key}_missing"))

    # -------------------------------------------------------------------------
    # 10. Erroneous Commands and Server Error Responses
    # -------------------------------------------------------------------------
    def test_real_server_empty_key_error(self):
        with self.assertRaises(RuvexCommandError) as ctx:
            self.client.get("")
        self.assertIn("Key cannot be empty", str(ctx.exception))

        with self.assertRaises(RuvexCommandError) as ctx:
            self.client.set("   ", "val")
        self.assertIn("Key cannot be empty", str(ctx.exception))

    def test_real_server_unknown_command_error(self):
        cmd = Command(type="INVALID_COMMAND_NAME", key="k", value="v")
        with self.assertRaises(RuvexCommandError) as ctx:
            self.client._execute(cmd)
        self.assertIn("Unknown command", str(ctx.exception))

    # -------------------------------------------------------------------------
    # 11. Connection Lifecycle and Close
    # -------------------------------------------------------------------------
    def test_real_server_connection_close(self):
        client = RuvexClient(self.host, self.port)
        self.assertTrue(client.is_connected)
        self.assertEqual(client.ping(), "PONG")

        client.close()
        self.assertFalse(client.is_connected)

        with RuvexClient(self.host, self.port) as cm_client:
            self.assertTrue(cm_client.is_connected)
            self.assertEqual(cm_client.ping(), "PONG")
        self.assertFalse(cm_client.is_connected)


if __name__ == "__main__":
    unittest.main()
