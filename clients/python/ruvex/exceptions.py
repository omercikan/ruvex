"""
Ruvex Exception Hierarchy.
"""


class RuvexError(Exception):
    """Base exception for all Ruvex client errors."""
    pass


class RuvexException(RuvexError):
    """
    General Ruvex exception, mirroring Java client's RuvexException.
    """
    def __init__(self, message: str, cause: Exception = None):
        super().__init__(message)
        self.message = message
        self.cause = cause
        if cause:
            self.__cause__ = cause


class RuvexConnectionError(RuvexException):
    """Raised when connection to Ruvex server fails or drops."""
    pass


class RuvexProtocolError(RuvexException):
    """Raised when framing, serialization, or deserialization fails."""
    pass


class RuvexCommandError(RuvexException):
    """Raised when the server returns an error response for a command."""
    def __init__(self, error_message: str):
        super().__init__(error_message)
        self.error_message = error_message
