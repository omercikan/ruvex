import json
import struct
import unittest

from ruvex.exceptions import RuvexConnectionError, RuvexProtocolError
from ruvex.models import Command, CommandType, ServerResponse
from ruvex.protocol import MAX_MESSAGE_SIZE, ProtocolHandler


class TestProtocol(unittest.TestCase):

    def setUp(self):
        self.handler = ProtocolHandler()

    def test_encode_command(self):
        cmd = Command(CommandType.SET, key="name", value="ruvex")
        encoded = self.handler.encode(cmd)

        self.assertGreaterEqual(len(encoded), 4)
        length = struct.unpack(">I", encoded[:4])[0]
        self.assertEqual(len(encoded), length + 4)

        payload = json.loads(encoded[4:].decode("utf-8"))
        self.assertEqual(payload, {"type": "SET", "key": "name", "value": "ruvex"})

    def test_encode_command_max_size_exceeded(self):
        small_handler = ProtocolHandler(max_message_size=10)
        cmd = Command(CommandType.SET, key="name", value="ruvex_value_very_long")
        with self.assertRaises(RuvexProtocolError) as ctx:
            small_handler.encode(cmd)
        self.assertIn("exceeds maximum allowed size", str(ctx.exception))

    def test_decode_response(self):
        raw = json.dumps({"success": True, "value": "PONG", "error": None}).encode("utf-8")
        resp = self.handler.decode(raw)
        self.assertTrue(resp.success)
        self.assertEqual(resp.value, "PONG")
        self.assertIsNone(resp.error)

    def test_decode_invalid_json(self):
        with self.assertRaises(RuvexProtocolError) as ctx:
            self.handler.decode(b"invalid json")
        self.assertIn("Failed to decode response JSON", str(ctx.exception))

    def test_decode_non_dict_json(self):
        with self.assertRaises(RuvexProtocolError) as ctx:
            self.handler.decode(b"[1, 2, 3]")
        self.assertIn("Expected JSON object", str(ctx.exception))


if __name__ == "__main__":
    unittest.main()
