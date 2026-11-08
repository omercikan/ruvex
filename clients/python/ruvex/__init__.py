"""
Ruvex Python SDK - Official client library for Ruvex in-memory key-value store.
"""

from ruvex.client import RuvexClient
from ruvex.exceptions import (
    RuvexCommandError,
    RuvexConnectionError,
    RuvexError,
    RuvexException,
    RuvexProtocolError,
)
from ruvex.models import Command, CommandType, ServerResponse
from ruvex.protocol import MAX_MESSAGE_SIZE, ProtocolHandler

__version__ = "1.0.0"
__all__ = [
    "RuvexClient",
    "RuvexError",
    "RuvexException",
    "RuvexConnectionError",
    "RuvexProtocolError",
    "RuvexCommandError",
    "Command",
    "CommandType",
    "ServerResponse",
    "ProtocolHandler",
    "MAX_MESSAGE_SIZE",
]
