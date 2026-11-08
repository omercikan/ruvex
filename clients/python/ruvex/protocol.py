"""
Ruvex binary protocol handler and framing implementation.
"""

import json
import socket
import struct
from typing import Any, Dict

from ruvex.exceptions import RuvexConnectionError, RuvexProtocolError
from ruvex.models import Command, ServerResponse

# 1 MiB framing limit enforced by server and client
MAX_MESSAGE_SIZE = 1024 * 1024


def recv_exact(sock: socket.socket, n: int) -> bytes:
    """
    Read exactly n bytes from the socket.
    Raises RuvexConnectionError if the connection is closed prematurely.
    """
    data = bytearray()
    while len(data) < n:
        try:
            chunk = sock.recv(n - len(data))
        except (socket.error, OSError) as e:
            raise RuvexConnectionError(f"Socket error while receiving data: {e}", cause=e) from e

        if not chunk:
            raise RuvexConnectionError("Connection closed by server while waiting for data")
        data.extend(chunk)
    return bytes(data)


class ProtocolHandler:
    """
    Handles length-prefixed framing and JSON serialization/deserialization.
    Matches the behavior of io.ruvex.client.internal.ProtocolHandler.
    """

    def __init__(self, max_message_size: int = MAX_MESSAGE_SIZE):
        self.max_message_size = max_message_size

    def encode(self, command: Command) -> bytes:
        """
        Encode a Command into a 4-byte big-endian length prefix followed by UTF-8 JSON.
        """
        try:
            payload = json.dumps(command.to_dict()).encode("utf-8")
        except (TypeError, ValueError) as e:
            raise RuvexProtocolError(f"Failed to serialize command: {e}", cause=e)

        if len(payload) > self.max_message_size:
            raise RuvexProtocolError(
                f"Message exceeds maximum allowed size ({len(payload)} > {self.max_message_size})"
            )

        header = struct.pack(">I", len(payload))
        return header + payload

    def decode(self, payload_bytes: bytes) -> ServerResponse:
        """
        Decode a UTF-8 JSON byte payload into a ServerResponse.
        """
        try:
            json_str = payload_bytes.decode("utf-8")
            data = json.loads(json_str)
            if not isinstance(data, dict):
                raise RuvexProtocolError("Expected JSON object in response payload")
            return ServerResponse.from_dict(data)
        except json.JSONDecodeError as e:
            raise RuvexProtocolError(f"Failed to decode response JSON: {e}", cause=e)
        except UnicodeDecodeError as e:
            raise RuvexProtocolError(f"Invalid UTF-8 encoding in response: {e}", cause=e)

    def send(self, sock: socket.socket, command: Command) -> None:
        """
        Serialize and send a Command over the socket.
        """
        data = self.encode(command)
        try:
            sock.sendall(data)
        except (socket.error, OSError) as e:
            raise RuvexConnectionError(f"Failed to send {command.type} command: {e}", cause=e) from e

    def receive(self, sock: socket.socket) -> ServerResponse:
        """
        Read a length-prefixed frame from the socket and deserialize it into a ServerResponse.
        """
        header = recv_exact(sock, 4)
        (length,) = struct.unpack(">I", header)

        if length <= 0 or length > self.max_message_size:
            raise RuvexProtocolError(f"Invalid message size: {length}")

        payload_bytes = recv_exact(sock, length)
        return self.decode(payload_bytes)
