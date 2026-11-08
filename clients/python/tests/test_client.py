import concurrent.futures
import socket
import unittest
from unittest.mock import MagicMock, patch

from ruvex.client import RuvexClient
from ruvex.exceptions import (
    RuvexCommandError,
    RuvexConnectionError,
    RuvexProtocolError,
)
from ruvex.models import Command, CommandType, ServerResponse


class TestRuvexClient(unittest.TestCase):

    def setUp(self):
        # Instantiate client with auto_connect=False to test without network
        self.client = RuvexClient(host="localhost", port=6379, auto_connect=False)

    def test_init_defaults(self):
        self.assertEqual(self.client.host, "localhost")
        self.assertEqual(self.client.port, 6379)
        self.assertEqual(self.client.timeout, 10.0)
        self.assertFalse(self.client.is_connected)

    @patch("ruvex.client.socket.create_connection")
    def test_connect_and_close(self, mock_create):
        mock_sock = MagicMock()
        mock_create.return_value = mock_sock

        self.client.connect()
        self.assertTrue(self.client.is_connected)
        mock_create.assert_called_once_with(("localhost", 6379), timeout=10.0)

        self.client.close()
        self.assertFalse(self.client.is_connected)
        mock_sock.close.assert_called_once()

    @patch("ruvex.client.socket.create_connection")
    def test_context_manager(self, mock_create):
        mock_sock = MagicMock()
        mock_create.return_value = mock_sock

        with RuvexClient(auto_connect=False) as c:
            self.assertTrue(c.is_connected)
        self.assertFalse(c.is_connected)
        mock_sock.close.assert_called_once()

    def test_command_set(self):
        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value="OK"))
        res = self.client.set("mykey", "myval")
        self.assertIsNone(res)

        self.client._execute.assert_called_once()
        cmd = self.client._execute.call_args[0][0]
        self.assertEqual(cmd.type, CommandType.SET)
        self.assertEqual(cmd.key, "mykey")
        self.assertEqual(cmd.value, "myval")

    def test_command_get(self):
        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value="hello"))
        val = self.client.get("greeting")
        self.assertEqual(val, "hello")

        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value=None))
        val_none = self.client.get("missing")
        self.assertIsNone(val_none)

    def test_command_delete(self):
        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value=1))
        self.assertTrue(self.client.delete("k"))

        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value=0))
        self.assertFalse(self.client.delete("k"))

    def test_command_exists(self):
        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value=True))
        self.assertTrue(self.client.exists("k"))

        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value=False))
        self.assertFalse(self.client.exists("k"))

    def test_command_dbsize(self):
        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value=42))
        self.assertEqual(self.client.dbsize(), 42)
        self.assertEqual(self.client.db_size(), 42)

    def test_command_ping(self):
        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value="PONG"))
        self.assertEqual(self.client.ping(), "PONG")

    def test_command_expire(self):
        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value=True))
        self.assertTrue(self.client.expire("k", 30))

        cmd = self.client._execute.call_args[0][0]
        self.assertEqual(cmd.type, CommandType.EXPIRE)
        self.assertEqual(cmd.key, "k")
        self.assertEqual(cmd.value, "30")

    def test_command_ttl(self):
        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value=25))
        self.assertEqual(self.client.ttl("k"), 25)

        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value=-1))
        self.assertEqual(self.client.ttl("k"), -1)

        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value=-2))
        self.assertEqual(self.client.ttl("k"), -2)

    def test_command_persist(self):
        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value=True))
        self.assertTrue(self.client.persist("k"))

        self.client._execute = MagicMock(return_value=ServerResponse(success=True, value=False))
        self.assertFalse(self.client.persist("k"))

    def test_server_error_raises_command_error(self):
        self.client._socket = MagicMock()
        self.client._protocol = MagicMock()
        self.client._protocol.receive.return_value = ServerResponse(
            success=False, value=None, error="Key cannot be empty."
        )

        with self.assertRaises(RuvexCommandError) as ctx:
            self.client.get("")
        self.assertEqual(ctx.exception.error_message, "Key cannot be empty.")

    # -------------------------------------------------------------------------
    # Connection Lifecycle & Error Resilience Tests
    # -------------------------------------------------------------------------

    def test_socket_closed_and_is_connected_reset_on_recv_connection_error(self):
        mock_sock = MagicMock()
        self.client._socket = mock_sock
        self.assertTrue(self.client.is_connected)

        # Protocol.receive raises RuvexConnectionError (e.g. premature EOF)
        self.client._protocol = MagicMock()
        self.client._protocol.receive.side_effect = RuvexConnectionError("Connection closed by server while waiting for data")

        with self.assertRaises(RuvexConnectionError):
            self.client.get("test_key")

        # Socket must be closed and is_connected must NOT stay True!
        self.assertFalse(self.client.is_connected)
        self.assertIsNone(self.client._socket)
        mock_sock.close.assert_called_once()

    def test_socket_closed_and_is_connected_reset_on_protocol_error(self):
        mock_sock = MagicMock()
        self.client._socket = mock_sock
        self.assertTrue(self.client.is_connected)

        # Protocol.receive raises RuvexProtocolError (e.g. invalid framing/size)
        self.client._protocol = MagicMock()
        self.client._protocol.receive.side_effect = RuvexProtocolError("Invalid message size: 9999999")

        with self.assertRaises(RuvexProtocolError):
            self.client.get("test_key")

        # Socket must be reset to avoid desynchronized framing
        self.assertFalse(self.client.is_connected)
        self.assertIsNone(self.client._socket)
        mock_sock.close.assert_called_once()

    @patch("ruvex.client.socket.create_connection")
    def test_auto_reconnect_after_connection_drop(self, mock_create):
        # First socket fails
        sock1 = MagicMock()
        # Second socket succeeds
        sock2 = MagicMock()
        mock_create.side_effect = [sock1, sock2]

        self.client.connect()
        self.assertEqual(self.client._socket, sock1)

        # Simulate drop on first socket
        self.client._protocol = MagicMock()
        self.client._protocol.receive.side_effect = RuvexConnectionError("Connection dropped")

        with self.assertRaises(RuvexConnectionError):
            self.client.ping()

        self.assertFalse(self.client.is_connected)
        sock1.close.assert_called_once()

        # Next command should automatically re-connect via connect()
        self.client._protocol.receive.side_effect = None
        self.client._protocol.receive.return_value = ServerResponse(success=True, value="PONG")

        pong = self.client.ping()
        self.assertEqual(pong, "PONG")
        self.assertTrue(self.client.is_connected)
        self.assertEqual(self.client._socket, sock2)

    def test_cause_chaining_on_socket_error(self):
        mock_sock = MagicMock()
        self.client._socket = mock_sock

        original_err = OSError("Connection reset by peer")
        self.client._protocol = MagicMock()
        self.client._protocol.send.side_effect = original_err

        with self.assertRaises(RuvexConnectionError) as ctx:
            self.client.ping()

        self.assertIs(ctx.exception.cause, original_err)
        self.assertIs(ctx.exception.__cause__, original_err)

    # -------------------------------------------------------------------------
    # Thread Safety Tests
    # -------------------------------------------------------------------------

    def test_thread_safety_concurrent_requests(self):
        call_order = []

        def mock_send(sock, cmd):
            call_order.append(f"send_{cmd.key}")

        def mock_receive(sock):
            # The last sent key determines response
            last_key = call_order[-1].replace("send_", "")
            call_order.append(f"recv_{last_key}")
            return ServerResponse(success=True, value=f"val_{last_key}")

        self.client._socket = MagicMock()
        self.client._protocol = MagicMock()
        self.client._protocol.send.side_effect = mock_send
        self.client._protocol.receive.side_effect = mock_receive

        def worker(thread_id):
            return self.client.get(f"k_{thread_id}")

        with concurrent.futures.ThreadPoolExecutor(max_workers=8) as executor:
            futures = [executor.submit(worker, i) for i in range(20)]
            results = [f.result() for f in futures]

        # Verify all 20 threads received their exact matching response
        for i, val in enumerate(results):
            self.assertEqual(val, f"val_k_{i}")

        # In call_order, because of the internal lock, every send must be immediately followed by its receive!
        for i in range(0, len(call_order), 2):
            send_item = call_order[i]
            recv_item = call_order[i + 1]
            self.assertTrue(send_item.startswith("send_"))
            self.assertTrue(recv_item.startswith("recv_"))
            self.assertEqual(send_item.replace("send_", ""), recv_item.replace("recv_", ""))


if __name__ == "__main__":
    unittest.main()
