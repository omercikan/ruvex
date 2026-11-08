# Ruvex Python SDK

Official, lightweight, zero-dependency Python client for the **Ruvex** in-memory key-value store.

---

## Features

- **Full Command Support:** Implements all 9 Ruvex commands (`SET`, `GET`, `DEL`, `EXISTS`, `DBSIZE`, `PING`, `EXPIRE`, `TTL`, `PERSIST`).
- **Binary Wire Protocol:** Implements length-prefixed framing (4-byte big-endian integer length + UTF-8 JSON payload).
- **Thread Safety:** `RuvexClient` instances are thread-safe. Concurrent requests across multiple threads are safely serialized over the socket via an internal `threading.Lock`.
- **Context Manager Support:** Clean resource lifecycle management using Python's `with` statement.
- **Robust Connection Lifecycle:** Automatic socket closure and connection reset on network errors or protocol desynchronization.
- **Rich Exception Hierarchy:** Clear distinction between connection errors, protocol errors, and server command validation errors with cause chaining.
- **Zero External Dependencies:** Built entirely with the Python Standard Library (`socket`, `struct`, `json`, `threading`).
- **Java Client Parity:** Follows the architectural principles and contracts of the official Java SDK (`clients/java`).

---

## Installation

Install in editable mode or from source:

```bash
cd clients/python
pip install -e . --no-build-isolation
```

---

## Quick Start

```python
from ruvex import RuvexClient, RuvexCommandError, RuvexConnectionError

try:
    with RuvexClient("localhost", 6379) as client:
        # Health check
        print(client.ping())  # "PONG"

        # Key-value storage
        client.set("language", "python")
        print(client.get("language"))  # "python"

        # Existence and count
        print(client.exists("language"))  # True
        print(client.dbsize())  # 1

        # Expiration and TTL
        client.expire("language", 60)
        print(client.ttl("language"))  # remaining seconds (> 0)

        client.persist("language")
        print(client.ttl("language"))  # -1 (persistent, no TTL)

        # Deletion
        print(client.delete("language"))  # True
        print(client.get("language"))  # None
except RuvexConnectionError as e:
    print(f"Connection failed: {e}")
except RuvexCommandError as e:
    print(f"Command error: {e}")
```

---

## API & Command Reference

### Initialization

```python
RuvexClient(
    host: str = "localhost",
    port: int = 6379,
    timeout: Optional[float] = 10.0,
    auto_connect: bool = True,
    max_message_size: int = 1048576,  # 1 MiB
)
```

### Commands & Verified Server Semantics

| Method | Returns | Description & Real Server Behavior |
|---|---|---|
| `set(key: str, value: str) -> None` | `None` | Stores a string value. Overwriting an existing key clears its expiration. Leading and trailing whitespace is trimmed by the server (`value.trim()`), while internal whitespace is preserved. |
| `get(key: str) -> Optional[str]` | `str` or `None` | Retrieves the string value. Returns `None` if the key does not exist or has expired. |
| `delete(key: str) -> bool` | `bool` | Deletes a key and its expiration. Returns `True` if the key was deleted, `False` if not found. |
| `exists(key: str) -> bool` | `bool` | Checks whether a key exists. Expired keys are lazily cleaned up and return `False`. |
| `dbsize() -> int` (alias: `db_size`) | `int` | Number of stored keys. Sweeps all expired keys before counting. |
| `ping() -> str` | `str` | Health check. Returns `"PONG"`. |
| `expire(key: str, seconds: int) -> bool` | `bool` | Sets time-to-live in seconds. Returns `True` if set, `False` if the key does not exist or `seconds <= 0`. |
| `ttl(key: str) -> int` | `int` | Remaining TTL in seconds (rounded up per `Math.ceil`). Returns `-1` if key exists but has no expiration, `-2` if key does not exist (or expired). |
| `persist(key: str) -> bool` | `bool` | Removes expiration, setting TTL back to `-1`. Returns `True` if expiration was removed, `False` if key missing or has no expiration. |

---

## Thread Safety

`RuvexClient` is **thread-safe**. It uses an internal `threading.Lock` to synchronize all socket reads and writes across threads:

- Multiple threads can safely share a single `RuvexClient` instance.
- Requests sent concurrently over the same instance are serialized sequentially over the single TCP connection.
- For high-throughput concurrent workloads, creating separate `RuvexClient` instances per thread/worker is recommended.

---

## Connection Lifecycle & Error Handling

All client exceptions inherit from `RuvexError` (and `RuvexException` for Java SDK parity):

```
RuvexError
 └── RuvexException
      ├── RuvexConnectionError   # Socket errors, connection refused, drops, premature EOF
      ├── RuvexProtocolError     # Framing errors, size limit (>1 MiB), or JSON decode failures
      └── RuvexCommandError      # Server-side validation errors (e.g. empty key)
```

### Resilient Socket Cleanup
When a socket drop (`RuvexConnectionError`) or stream framing corruption (`RuvexProtocolError`) occurs during a command, `RuvexClient`:
1. Immediately closes and resets the underlying socket (`is_connected` becomes `False`).
2. Preserves the original root cause exception (`cause` and `__cause__`).
3. Automatically reconnects on the next command execution when `auto_connect=True`.

---

## Running Tests

### 1. Complete Test Suite
Runs all unit tests, in-memory mock server tests, and live real server integration tests:

```bash
cd clients/python
python -m unittest discover -s tests -p "test_*.py" -v
```

### 2. Test Suite Structure
- `tests/test_models.py`: Data models and enum validations.
- `tests/test_protocol.py`: Length-prefixed framing and JSON codec tests.
- `tests/test_client.py`: Client method unit tests, socket error recovery, and thread safety tests.
- `tests/test_mock_server.py`: In-memory simulated server integration tests.
- `tests/test_real_server.py`: Live integration tests against the actual compiled Java `RuvexServerApplication`.
