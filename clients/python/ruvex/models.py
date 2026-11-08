"""
Ruvex protocol data models and command types.
"""

from dataclasses import dataclass
from enum import Enum
from typing import Any, Optional


class CommandType(str, Enum):
    """
    Supported Ruvex commands.
    Inherits from str so .value directly evaluates to string.
    """
    SET = "SET"
    GET = "GET"
    DEL = "DEL"
    EXISTS = "EXISTS"
    DBSIZE = "DBSIZE"
    PING = "PING"
    EXPIRE = "EXPIRE"
    TTL = "TTL"
    PERSIST = "PERSIST"

    def __str__(self) -> str:
        return self.value


@dataclass(frozen=True)
class Command:
    """
    Represents an outgoing command request to the Ruvex server.
    Mirrors io.ruvex.client.internal.Command.
    """
    type: CommandType
    key: Optional[str] = None
    value: Optional[str] = None

    def to_dict(self) -> dict:
        return {
            "type": self.type.value if isinstance(self.type, CommandType) else str(self.type),
            "key": self.key,
            "value": str(self.value) if self.value is not None else None,
        }


@dataclass(frozen=True)
class ServerResponse:
    """
    Represents an incoming response from the Ruvex server.
    Mirrors io.ruvex.client.internal.ServerResponse.
    """
    success: bool
    value: Any = None
    error: Optional[str] = None

    @classmethod
    def from_dict(cls, data: dict) -> "ServerResponse":
        return cls(
            success=bool(data.get("success", False)),
            value=data.get("value"),
            error=data.get("error"),
        )
