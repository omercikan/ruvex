"""
Ruvex Python Client implementation.
Mirrors io.ruvex.client.RuvexClient with full 9-command support, thread safety, and Pythonic enhancements.
"""

import socket
import threading
from typing import Any, Optional

from ruvex.exceptions import (
    RuvexCommandError,
    RuvexConnectionError,
    RuvexException,
    RuvexProtocolError,
)
from ruvex.models import Command, CommandType, ServerResponse
from ruvex.protocol import MAX_MESSAGE_SIZE, ProtocolHandler


class RuvexClient:
    """
    Client for interacting with a Ruvex in-memory key-value store server.

    Implements all 9 Ruvex commands, binary framing, thread safety, and context manager support.

    Usage:
        with RuvexClient("localhost", 6379) as client:
            client.ping()
            client.set("key", "value")
            print(client.get("key"))
    """

    def __init__(
        self,
        host: str = "localhost",
        port: int = 6379,
        timeout: Optional[float] = 10.0,
        auto_connect: bool = True,
        max_message_size: int = MAX_MESSAGE_SIZE,
        sock: Optional[Any] = None,
    ):
        self.host = host
        self.port = port
        self.timeout = timeout
        self.max_message_size = max_message_size
        self._protocol = ProtocolHandler(max_message_size=max_message_size)
        self._socket = sock
        self._lock = threading.RLock()

        if auto_connect and self._socket is None:
            self.connect()

    def connect(self) -> None:
        """Establishes the TCP connection to the Ruvex server."""
        with self._lock:
            if self._socket is not None:
                return

            try:
                sock = socket.create_connection(
                    (self.host, self.port),
                    timeout=self.timeout,
                )
                # Disable Nagle's algorithm for lower latency
                try:
                    sock.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
                except (OSError, AttributeError):
                    pass

                self._socket = sock
            except (socket.error, OSError) as e:
                self._socket = None
                raise RuvexConnectionError(
                    f"Could not connect to Ruvex server at {self.host}:{self.port}: {e}",
                    cause=e,
                ) from e

    @property
    def is_connected(self) -> bool:
        """Returns True if the client socket is active."""
        return self._socket is not None

    def close(self) -> None:
        """Closes the connection to the Ruvex server."""
        with self._lock:
            if self._socket is not None:
                try:
                    self._socket.close()
                except OSError:
                    pass
                finally:
                    self._socket = None

    def __enter__(self) -> "RuvexClient":
        if not self.is_connected:
            self.connect()
        return self

    def __exit__(self, exc_type, exc_val, exc_tb) -> None:
        self.close()

    def _execute(self, command: Command) -> ServerResponse:
        """
        Sends a command to the server and receives the response.
        Thread-safe via internal lock.
        Ensures socket is closed and cleaned up on any connection or protocol failure.
        """
        with self._lock:
            if not self.is_connected:
                self.connect()

            try:
                self._protocol.send(self._socket, command)
                response = self._protocol.receive(self._socket)
            except (socket.error, OSError) as e:
                self.close()
                raise RuvexConnectionError(
                    f"Failed to send {command.type} command: {e}",
                    cause=e,
                ) from e
            except RuvexConnectionError as e:
                # Connection dropped or premature EOF during recv_exact
                self.close()
                raise
            except RuvexProtocolError as e:
                # Corrupted stream/framing; socket must be reset
                self.close()
                raise
            except Exception as e:
                self.close()
                raise RuvexConnectionError(
                    f"Unexpected error communicating with Ruvex server: {e}",
                    cause=e,
                ) from e

            if not response.success:
                raise RuvexCommandError(response.error or "Unknown server error")

            return response

    # -------------------------------------------------------------------------
    # Command Implementations
    # -------------------------------------------------------------------------

    def set(self, key: str, value: str) -> None:
        """
        Stores a string value for the given key.
        Matches Java Client: void set(String key, String value).

        Note: Overwriting a key also removes any expiration on it.
        The server automatically trims surrounding whitespace.
        """
        command = Command(CommandType.SET, key=key, value=value)
        self._execute(command)

    def get(self, key: str) -> Optional[str]:
        """
        Retrieves the string value of the given key.
        Matches Java Client: String get(String key).

        Returns None if the key does not exist or has expired.
        """
        command = Command(CommandType.GET, key=key)
        response = self._execute(command)
        val = response.value
        return str(val) if val is not None else None

    def delete(self, key: str) -> bool:
        """
        Deletes a key and its expiration.
        Matches Java Client: boolean delete(String key).

        Returns True if the key was deleted, False if it was not found.
        """
        command = Command(CommandType.DEL, key=key)
        response = self._execute(command)
        if response.value is None:
            return False
        return int(response.value) > 0

    def exists(self, key: str) -> bool:
        """
        Checks whether a key exists.
        Matches Java Client: boolean exists(String key).

        Returns True if the key exists, False if not (or if expired).
        """
        command = Command(CommandType.EXISTS, key=key)
        response = self._execute(command)
        return bool(response.value)

    def dbsize(self) -> int:
        """
        Returns the number of keys currently stored in the database.
        Matches Java Client: long dbSize().
        """
        command = Command(CommandType.DBSIZE)
        response = self._execute(command)
        return int(response.value) if response.value is not None else 0

    def db_size(self) -> int:
        """Snake_case alias for dbsize()."""
        return self.dbsize()

    def ping(self) -> str:
        """
        Pings the server for health check.
        Matches Java Client: String ping().

        Returns 'PONG'.
        """
        command = Command(CommandType.PING)
        response = self._execute(command)
        return str(response.value)

    def expire(self, key: str, seconds: int) -> bool:
        """
        Sets a time-to-live (in seconds) on a key.
        Matches Server EXPIRE command.

        Returns True if the timeout was set, False if the key does not exist
        or if seconds is not positive.
        """
        command = Command(CommandType.EXPIRE, key=key, value=str(seconds))
        response = self._execute(command)
        return bool(response.value)

    def ttl(self, key: str) -> int:
        """
        Returns the remaining time to live of a key that has an expiration.
        Matches Server TTL command.

        Returns:
            Remaining seconds (rounded up per Math.ceil on server) if key has an expiration.
            -1 if the key exists but has no associated expiration.
            -2 if the key does not exist (or has already expired).
        """
        command = Command(CommandType.TTL, key=key)
        response = self._execute(command)
        return int(response.value) if response.value is not None else -2

    def persist(self, key: str) -> bool:
        """
        Removes the expiration from a key, making it persistent.
        Matches Server PERSIST command.

        Returns True if the expiration was removed, False if the key
        does not exist or has no expiration.
        """
        command = Command(CommandType.PERSIST, key=key)
        response = self._execute(command)
        return bool(response.value)
