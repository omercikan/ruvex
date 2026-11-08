import json
import struct
import time
import unittest

from ruvex.client import RuvexClient
from ruvex.exceptions import RuvexCommandError


class MockRuvexSocket:
    """
    In-memory socket implementation mimicking a connected TCP socket to a Ruvex server.
    Handles length-prefixed JSON frames and simulates Ruvex server logic.
    """

    def __init__(self):
        self.send_buf = bytearray()
        self.recv_buf = bytearray()
        self.closed = False
        self.data = {}
        self.expirations = {}

    def sendall(self, data: bytes) -> None:
        if self.closed:
            raise OSError("Socket is closed")
        self.send_buf.extend(data)

        # Check if we have at least 4 bytes for length prefix
        while len(self.send_buf) >= 4:
            (length,) = struct.unpack(">I", self.send_buf[:4])
            if len(self.send_buf) < 4 + length:
                break  # Wait for full payload

            payload_bytes = bytes(self.send_buf[4 : 4 + length])
            del self.send_buf[: 4 + length]

            self._handle_frame(payload_bytes)

    def _handle_frame(self, payload_bytes: bytes) -> None:
        req = json.loads(payload_bytes.decode("utf-8"))
        cmd_type = req.get("type", "").upper()
        key = req.get("key")
        val = req.get("value")

        res = self._process_command(cmd_type, key, val)
        res_bytes = json.dumps(res).encode("utf-8")
        frame = struct.pack(">I", len(res_bytes)) + res_bytes
        self.recv_buf.extend(frame)

    def recv(self, n: int) -> bytes:
        if self.closed:
            return b""
        chunk = bytes(self.recv_buf[:n])
        del self.recv_buf[:n]
        return chunk

    def close(self) -> None:
        self.closed = True

    def setsockopt(self, *args, **kwargs) -> None:
        pass

    def _clean_expired(self, key):
        now = time.time()
        if key in self.expirations and self.expirations[key] <= now:
            del self.expirations[key]
            self.data.pop(key, None)
            return True
        return False

    def _process_command(self, cmd_type, key, val):
        if cmd_type == "PING":
            return {"success": True, "value": "PONG", "error": None}

        if cmd_type == "DBSIZE":
            now = time.time()
            expired_keys = [k for k, exp in self.expirations.items() if exp <= now]
            for k in expired_keys:
                del self.expirations[k]
                self.data.pop(k, None)
            return {"success": True, "value": len(self.data), "error": None}

        # Remaining commands require key
        if not key or not str(key).strip():
            return {"success": False, "value": None, "error": "Key cannot be empty."}

        self._clean_expired(key)

        if cmd_type == "SET":
            if val is None:
                return {"success": False, "value": None, "error": "Value cannot be null."}
            self.data[key] = str(val).strip()
            self.expirations.pop(key, None)
            return {"success": True, "value": "OK", "error": None}

        elif cmd_type == "GET":
            return {"success": True, "value": self.data.get(key), "error": None}

        elif cmd_type == "DEL":
            deleted = 1 if key in self.data else 0
            self.data.pop(key, None)
            self.expirations.pop(key, None)
            return {"success": True, "value": deleted, "error": None}

        elif cmd_type == "EXISTS":
            exists = key in self.data
            return {"success": True, "value": exists, "error": None}

        elif cmd_type == "EXPIRE":
            try:
                seconds = int(val)
            except (TypeError, ValueError):
                return {"success": False, "value": None, "error": "Expiration time must be a number."}
            if seconds <= 0 or key not in self.data:
                return {"success": True, "value": False, "error": None}
            self.expirations[key] = time.time() + seconds
            return {"success": True, "value": True, "error": None}

        elif cmd_type == "TTL":
            if key not in self.data:
                return {"success": True, "value": -2, "error": None}
            if key not in self.expirations:
                return {"success": True, "value": -1, "error": None}
            rem = int(self.expirations[key] - time.time())
            if rem <= 0:
                self._clean_expired(key)
                return {"success": True, "value": -2, "error": None}
            return {"success": True, "value": rem, "error": None}

        elif cmd_type == "PERSIST":
            if key not in self.data or key not in self.expirations:
                return {"success": True, "value": False, "error": None}
            del self.expirations[key]
            return {"success": True, "value": True, "error": None}

        return {"success": False, "value": None, "error": f"Unknown command: {cmd_type}"}


class TestMockServerIntegration(unittest.TestCase):

    def setUp(self):
        self.mock_socket = MockRuvexSocket()
        self.client = RuvexClient(auto_connect=False, sock=self.mock_socket)

    def tearDown(self):
        self.client.close()

    def test_full_command_suite(self):
        # PING
        self.assertEqual(self.client.ping(), "PONG")

        # SET & GET
        self.client.set("username", "omercikan")
        self.assertEqual(self.client.get("username"), "omercikan")

        # EXISTS
        self.assertTrue(self.client.exists("username"))
        self.assertFalse(self.client.exists("unknown_key"))

        # DBSIZE
        self.assertEqual(self.client.dbsize(), 1)
        self.assertEqual(self.client.db_size(), 1)

        # TTL before expire
        self.assertEqual(self.client.ttl("username"), -1)

        # EXPIRE
        self.assertTrue(self.client.expire("username", 100))
        self.assertGreaterEqual(self.client.ttl("username"), 90)

        # PERSIST
        self.assertTrue(self.client.persist("username"))
        self.assertEqual(self.client.ttl("username"), -1)

        # DELETE
        self.assertTrue(self.client.delete("username"))
        self.assertFalse(self.client.delete("username"))
        self.assertIsNone(self.client.get("username"))
        self.assertFalse(self.client.exists("username"))
        self.assertEqual(self.client.dbsize(), 0)

    def test_errors(self):
        # Empty key error
        with self.assertRaises(RuvexCommandError) as ctx:
            self.client.get("")
        self.assertIn("Key cannot be empty", str(ctx.exception))

        # Non-existent key TTL
        self.assertEqual(self.client.ttl("missing_key"), -2)


if __name__ == "__main__":
    unittest.main()
