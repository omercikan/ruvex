import unittest

from ruvex.models import Command, CommandType, ServerResponse


class TestModels(unittest.TestCase):

    def test_command_types(self):
        expected = ["SET", "GET", "DEL", "EXISTS", "DBSIZE", "PING", "EXPIRE", "TTL", "PERSIST"]
        for name in expected:
            cmd = CommandType(name)
            self.assertEqual(cmd.value, name)
            self.assertEqual(str(cmd), name)

    def test_command_to_dict(self):
        cmd = Command(CommandType.SET, key="foo", value="bar")
        d = cmd.to_dict()
        self.assertEqual(d, {"type": "SET", "key": "foo", "value": "bar"})

        cmd_ping = Command(CommandType.PING)
        self.assertEqual(cmd_ping.to_dict(), {"type": "PING", "key": None, "value": None})

        cmd_expire = Command(CommandType.EXPIRE, key="k", value="60")
        self.assertEqual(cmd_expire.to_dict(), {"type": "EXPIRE", "key": "k", "value": "60"})

    def test_server_response_from_dict(self):
        resp_success = ServerResponse.from_dict({"success": True, "value": "OK", "error": None})
        self.assertTrue(resp_success.success)
        self.assertEqual(resp_success.value, "OK")
        self.assertIsNone(resp_success.error)

        resp_error = ServerResponse.from_dict({
            "success": False,
            "value": None,
            "error": "Key cannot be empty."
        })
        self.assertFalse(resp_error.success)
        self.assertIsNone(resp_error.value)
        self.assertEqual(resp_error.error, "Key cannot be empty.")

        # Numeric / boolean value conversions
        resp_num = ServerResponse.from_dict({"success": True, "value": 1, "error": None})
        self.assertEqual(resp_num.value, 1)

        resp_bool = ServerResponse.from_dict({"success": True, "value": True, "error": None})
        self.assertTrue(resp_bool.value)


if __name__ == "__main__":
    unittest.main()
