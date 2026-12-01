<p align="center">
  <img width="160" alt="Ruvex logo" src="https://github.com/user-attachments/assets/4b1a69f4-529e-4450-814e-1d29c92166a9" />
</p>

<h1 align="center">Ruvex</h1>

<p align="center">
  A lightweight, in-memory key-value store written in Java — with its own TCP protocol,<br>
  an interactive CLI, official Java and Python clients, and a benchmark tool.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-26-ED8B00?logo=openjdk&logoColor=white" alt="Java 26">
  <img src="https://img.shields.io/badge/Python%20client-3.8%2B-3776AB?logo=python&logoColor=white" alt="Python 3.8+">
  <img src="https://img.shields.io/badge/Build-Maven%20multi--module-C71A36?logo=apachemaven&logoColor=white" alt="Maven multi-module">
  <img src="https://img.shields.io/badge/License-Apache%202.0-blue" alt="Apache 2.0 license">
  <img src="https://img.shields.io/badge/Commands-9-16A34A" alt="9 commands">
  <img src="https://img.shields.io/badge/Status-early%20development-F59E0B" alt="Status: early development">
</p>

<p align="center">
  <a href="#quick-start">Quick start</a> ·
  <a href="#clients">Clients</a> ·
  <a href="#ruvex-cli">CLI</a> ·
  <a href="#wire-protocol">Protocol</a> ·
  <a href="#supported-commands">Commands</a> ·
  <a href="#known-limitations">Limitations</a> ·
  <a href="#roadmap">Roadmap</a>
</p>

---

Ruvex is inspired by Redis but is an independent project with its own architecture, command model and wire protocol. Clients exchange **length-prefixed JSON messages** over plain TCP, so Redis clients such as `redis-cli` cannot connect to it — use the bundled CLI or one of the official clients instead.

> **Status: early development.** Ruvex currently offers an in-memory string store, key expiration and a multi-threaded TCP server. It has no persistence, authentication or encryption and is **not production-ready**. See [Known Limitations](#known-limitations) and the [Roadmap](#roadmap).

## Table of Contents

- [Highlights](#highlights)
- [Quick start](#quick-start)
- [Architecture](#architecture)
- [Clients](#clients)
    - [Java client](#java-client)
    - [Python client](#python-client)
- [Ruvex CLI](#ruvex-cli)
- [Benchmark](#benchmark)
- [Wire protocol](#wire-protocol)
- [Supported commands](#supported-commands)
- [Using the core engine directly](#using-the-core-engine-directly)
- [Configuration](#configuration)
- [Testing](#testing)
- [Project structure](#project-structure)
- [Technical details](#technical-details)
- [Known limitations](#known-limitations)
- [Roadmap](#roadmap)
- [License](#license)

## Highlights

Everything listed here is implemented in the current source tree.

- **Nine commands** — `SET`, `GET`, `DEL`, `EXISTS`, `DBSIZE`, `PING`, `EXPIRE`, `TTL`, `PERSIST`
- **Key expiration** with second-level granularity (lazy removal)
- **Multi-threaded TCP server** with a bounded thread pool
- **Typed responses** — numbers and booleans are real JSON numbers and booleans, not strings
- **Official clients** for [Java](#java-client) and [Python](#python-client) (the Python client has zero dependencies)
- **Interactive CLI** with `CONNECT`, `HELP` and all data commands
- **Benchmark tool** reporting average latency, P50/P95/P99 and throughput, with CSV export
- **Clean module boundaries** — the engine knows nothing about sockets or JSON, and the protocol module knows nothing about commands or storage
- **Tested** — 40 JUnit tests for the CLI (including end-to-end tests against a real in-process server) and 40 `unittest` tests for the Python client

## Quick start

### Requirements

- JDK 26 (the build sets `maven.compiler.source` and `maven.compiler.target` to `26`)
- Maven — or just use the bundled Maven Wrapper (`mvnw`)
- Python 3.8+ (only for the Python client)

### Build

```bash
git clone https://github.com/omercikan/ruvex.git
cd ruvex

# Linux/macOS, first time only: the wrapper script may not be executable
chmod +x mvnw

./mvnw clean install        # Windows: mvnw.cmd clean install
```

The build runs the CLI test suite, which starts a temporary server on a free port.

### Start the server

The POMs do not configure an executable JAR, so start the server from your IDE (run `RuvexServerApplication`; the repository includes IntelliJ IDEA settings targeting JDK 26) or with the Maven exec plugin:

```bash
./mvnw -pl ruvex-server exec:java -Dexec.mainClass=RuvexServerApplication
```

```
Ruvex server started on port 6379
```

### Talk to it

In a second terminal, start the [CLI](#ruvex-cli):

```bash
./mvnw -pl ruvex-cli exec:java -Dexec.mainClass=io.ruvex.cli.RuvexCliApplication
```

```
ruvex> CONNECT localhost 6379
localhost/127.0.0.1:6379> SET name ruvex
OK
localhost/127.0.0.1:6379> GET name
ruvex
localhost/127.0.0.1:6379> EXPIRE name 30
true
localhost/127.0.0.1:6379> TTL name
30
```

> The default port, `6379`, is also Redis's default port. If a Redis instance is already running locally, stop it or change the port in `RuvexServerApplication` first (see [Configuration](#configuration)).

## Architecture

Ruvex is a multi-module Maven project:

| Module | Responsibility | Main dependencies |
|---|---|---|
| `ruvex-core` | Storage, command model, command handlers, dispatcher, engine | Lombok (compile-time only) |
| `ruvex-protocol` | Request/response models and the encoder/decoder for the wire format | Jackson Databind |
| `ruvex-server` | TCP server, per-connection handler, server configuration, entry point | `ruvex-core`, `ruvex-protocol` |
| `ruvex-cli` | Interactive command-line client | Jackson, `ruvex-protocol`; JUnit (tests) |
| `clients/java` (`ruvex-client`) | Java client SDK | Jackson Databind |
| `ruvex-benchmark` | Load generator and latency/throughput reporting | `ruvex-client`, OpenCSV |
| `clients/python` | Python client SDK (not a Maven module) | none (standard library only) |

`ruvex-core` and `ruvex-protocol` do not depend on each other. The server is the only module that knows both: it translates a `ProtocolRequest` into a `Command` and a `CommandResult` into a `ProtocolResponse`.

```mermaid
graph TD
    server["ruvex-server<br/>TcpServer, ClientHandler, ServerConfig"]
    protocol["ruvex-protocol<br/>ProtocolEncoder, ProtocolDecoder, models"]
    core["ruvex-core<br/>RuvexEngine, CommandDispatcher, handlers, InMemoryStore"]
    cli["ruvex-cli<br/>interactive terminal client"]
    jclient["clients/java<br/>RuvexClient"]
    bench["ruvex-benchmark<br/>workloads, metrics, CSV export"]
    pyclient["clients/python<br/>RuvexClient"]

    server --> protocol
    server --> core
    cli --> protocol
    bench --> jclient

    cli -. TCP .-> server
    jclient -. TCP .-> server
    pyclient -. TCP .-> server
```

Inside `ruvex-core`, a command flows through these layers:

```mermaid
graph LR
    A[Command] --> B[RuvexEngine]
    B --> C[CommandDispatcher]
    C --> D[CommandHandler]
    D --> E[Storage / InMemoryStore]
    D --> F[CommandResult]
```

### Request lifecycle

1. `TcpServer` accepts a connection and submits a `ClientHandler` for it to a thread pool. The handler owns the connection until it closes.
2. The handler reads a 4-byte length, then exactly that many bytes of JSON.
3. `ProtocolDecoder` turns the frame into a `ProtocolRequest`.
4. The handler maps `type` to a `CommandType` and calls `RuvexEngine`, which routes the command through `CommandDispatcher` to the matching handler.
5. The handler operates on `InMemoryStore` and returns a `CommandResult`.
6. The result is converted to a `ProtocolResponse`, encoded, and written back. The handler then waits for the next request on the same connection.

```mermaid
sequenceDiagram
    participant C as Client
    participant H as ClientHandler
    participant D as ProtocolDecoder / Encoder
    participant E as RuvexEngine
    participant S as InMemoryStore

    C->>H: [4-byte length][JSON request]
    H->>D: decode(frame)
    D-->>H: ProtocolRequest
    H->>E: execute(Command)
    E->>S: handler operates on store
    S-->>E: result
    E-->>H: CommandResult
    H->>D: encode(ProtocolResponse)
    H-->>C: [4-byte length][JSON response]
```

## Clients

Both clients implement all nine commands, use the same wire protocol, and raise an error when the server returns `success: false`.

### Java client

The Java client lives in `clients/java` (artifact `io.ruvex:ruvex-client`). After `./mvnw install`, add it to another Maven project:

```xml
<dependency>
    <groupId>io.ruvex</groupId>
    <artifactId>ruvex-client</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

```java
import io.ruvex.client.RuvexClient;

try (RuvexClient client = new RuvexClient("localhost", 6379)) {
    System.out.println(client.ping());                  // PONG

    client.set("username", "Omer");
    System.out.println(client.get("username"));         // Omer
    System.out.println(client.exists("username"));      // true
    System.out.println(client.dbSize());                // 1

    client.expire("username", 300L);
    System.out.println(client.ttl("username"));         // 300
    client.persist("username");
    System.out.println(client.ttl("username"));         // -1

    client.delete("username");
}
```

| Method | Returns | Notes |
|---|---|---|
| `set(String key, String value)` | `void` | |
| `get(String key)` | `String` | `null` if missing or expired |
| `delete(String key)` | `boolean` | `true` if a key was deleted |
| `exists(String key)` | `boolean` | |
| `dbSize()` | `long` | |
| `ping()` | `String` | `"PONG"` |
| `expire(String key, long seconds)` | `boolean` | |
| `ttl(String key)` | `long` | `-1` no expiration, `-2` no such key |
| `persist(String key)` | `boolean` | |

Server-side errors and I/O failures surface as the unchecked `io.ruvex.client.exception.RuvexException`. A runnable example is in `clients/java/.../ClientApplication.java`.

### Python client

The Python SDK lives in `clients/python`. It is a zero-dependency package (standard library only), supports Python 3.8+, and is thread-safe — calls on a shared client are serialized with an internal lock.

```bash
pip install -e clients/python
```

```python
from ruvex import RuvexClient, RuvexCommandError, RuvexConnectionError

try:
    with RuvexClient("localhost", 6379) as client:
        print(client.ping())              # PONG

        client.set("language", "python")
        print(client.get("language"))     # python
        print(client.exists("language"))  # True

        client.expire("language", 60)
        print(client.ttl("language"))     # remaining seconds

        print(client.delete("language"))  # True
        print(client.get("language"))     # None
except RuvexConnectionError as e:
    print(f"Connection failed: {e}")
except RuvexCommandError as e:
    print(f"Command error: {e}")
```

Errors derive from `RuvexError`: `RuvexConnectionError`, `RuvexProtocolError` and `RuvexCommandError`. After a connection or protocol failure the client resets its socket and reconnects on the next call. See [`clients/python/README.md`](clients/python/README.md) for the full API reference.

### Other languages

The protocol is just length-prefixed JSON, so any language with a TCP socket can talk to Ruvex. A minimal dependency-free Python example:

```python
import json, socket, struct

def recv_exact(sock, n):
    data = b""
    while len(data) < n:
        chunk = sock.recv(n - len(data))
        if not chunk:
            raise ConnectionError("connection closed by server")
        data += chunk
    return data

def send(sock, type_, key=None, value=None):
    payload = json.dumps({"type": type_, "key": key, "value": value}).encode("utf-8")
    sock.sendall(struct.pack(">I", len(payload)) + payload)
    (length,) = struct.unpack(">I", recv_exact(sock, 4))
    return json.loads(recv_exact(sock, length))

with socket.create_connection(("localhost", 6379)) as s:
    print(send(s, "PING"))
    print(send(s, "SET", "language", "java"))
    print(send(s, "GET", "language"))
    print(send(s, "DEL", "language"))
    print(send(s, "GET", "language"))
```

```
{'success': True, 'value': 'PONG', 'error': None}
{'success': True, 'value': 'OK', 'error': None}
{'success': True, 'value': 'java', 'error': None}
{'success': True, 'value': 1, 'error': None}
{'success': True, 'value': None, 'error': None}
```

## Ruvex CLI

`ruvex-cli` is an interactive terminal client. Start it (see [Quick start](#talk-to-it)), connect with `CONNECT <host> <port>`, then type commands. Command names are case-insensitive.

| Command | Description |
|---|---|
| `CONNECT <host> <port>` | Connect to a Ruvex server |
| `DISCONNECT` | Close the current connection |
| `PING` | Check the connection |
| `SET <key> <value>` | Store a value (everything after the key is the value) |
| `GET <key>` | Read a value (prints `null` if missing) |
| `DEL <key>` | Delete a key |
| `EXISTS <key>` | Check whether a key exists |
| `DBSIZE` | Number of stored keys |
| `EXPIRE <key> <seconds>` | Set a time-to-live |
| `TTL <key>` | Remaining time-to-live |
| `PERSIST <key>` | Remove the expiration |
| `HELP` | List commands |
| `EXIT` | Quit the CLI |

Keys cannot contain spaces, and runs of whitespace inside a `SET` value are collapsed to a single space.

## Benchmark

`ruvex-benchmark` measures read performance against a running server. It loads a set of keys, warms up, then runs the measured phase with several concurrent clients and prints a report:

```
========== RUVEX BENCHMARK ==========
Total Operations : ...
Average Latency  : ... ms
P50              : ... ms
P95              : ... ms
P99              : ... ms
Throughput       : ... ops/sec
=====================================
```

Run `io.ruvex.benchmark.BenchmarkApplication` from your IDE or with the exec plugin:

```bash
./mvnw -pl ruvex-benchmark exec:java -Dexec.mainClass=io.ruvex.benchmark.BenchmarkApplication
```

Each run appends a row (client count, key count, timestamp, total operations, average latency, P50/P95/P99, throughput) to `benchmark-results.csv` in the working directory; the file is git-ignored. Results depend heavily on your hardware, JVM and whether client and server share a machine, so no reference numbers are published here.

The workload is currently a random-key `GET` loop, and the parameters are fixed in `BenchmarkApplication`:

| Parameter | Value |
|---|---|
| Target | `localhost:6379` |
| Concurrent clients | 5 |
| Measured operations | 10,000 |
| Warm-up operations | 1,000 |
| Preloaded keys | 1,000 (`benchmark-test-key:<n>`) |

## Wire protocol

Every message, in both directions, uses the same framing:

```
+---------------------------+------------------------------+
| length (4 bytes, int)     | payload (UTF-8 JSON)         |
| big-endian                | exactly `length` bytes       |
+---------------------------+------------------------------+
```

The length counts only the JSON payload, not the 4 length bytes. The maximum accepted payload is 1 MiB (1,048,576 bytes).

**Request**

```json
{"type": "SET", "key": "name", "value": "ruvex"}
```

| Field | Type | Description |
|---|---|---|
| `type` | string | Command name (required) |
| `key` | string | Target key. Not needed for `PING` and `DBSIZE` |
| `value` | string | Value for `SET`, or the number of seconds for `EXPIRE`. Not used by other commands |

**Response**

```json
{"success": true, "value": "OK", "error": null}
```

| Field | Type | Description |
|---|---|---|
| `success` | boolean | `true` if the command was executed, `false` on a validation or unknown-command error |
| `value` | string, number, boolean or null | Result of the command, typed as listed under [Supported commands](#supported-commands) |
| `error` | string or null | Error message when `success` is `false` |

> **Upgrading from an older version?** The request field was previously named `command` and every result was serialized as a string. It is now `type`, and results are typed (`1` instead of `"1"`, `true` instead of `"true"`).

## Supported commands

Command names are matched against the `CommandType` enum after upper-casing (see the locale caveat in [Known Limitations](#known-limitations)). Unused fields are ignored.

| Command | Request fields | Description | Success `value` |
|---|---|---|---|
| `SET` | `key`, `value` | Stores a string. The value is trimmed. Overwriting a key also clears its expiration | `"OK"` |
| `GET` | `key` | Returns the value, or `null` if the key does not exist or has expired | string or `null` |
| `DEL` | `key` | Deletes a key and its expiration | `1` if deleted, `0` if not found |
| `EXISTS` | `key` | Checks whether a key exists (expired keys count as missing) | `true` / `false` |
| `DBSIZE` | none | Number of stored keys, after removing expired ones | number |
| `PING` | none | Health check | `"PONG"` |
| `EXPIRE` | `key`, `value` (seconds) | Sets a time-to-live. Must be a positive integer and the key must exist | `true` if set, `false` otherwise |
| `TTL` | `key` | Remaining time-to-live in seconds, rounded up | seconds; `-1` no expiration; `-2` no such key |
| `PERSIST` | `key` | Removes the expiration from a key | `true` if an expiration was removed, `false` otherwise |

### Errors

| Condition | Response |
|---|---|
| `key` missing or blank (`SET`, `GET`, `DEL`, `EXISTS`, `EXPIRE`, `TTL`, `PERSIST`) | `success: false`, `error: "Key cannot be empty."` |
| `SET` without a `value` | `success: false`, `error: "Value cannot be null."` |
| `EXPIRE` with a non-numeric `value` | `success: false`, `error: "Expiration time must be a number."` |
| Unrecognized command name | `success: false`, `error: "Unknown command: <name>"` |

## Using the core engine directly

The engine has no networking dependency, so it can be embedded in plain Java code. This mirrors the wiring in `RuvexCoreApplication`:

```java
import command.Command;
import command.CommandDispatcher;
import command.CommandResult;
import command.CommandType;
import command.handler.*;
import engine.RuvexEngine;
import storage.InMemoryStore;

public class EmbeddedExample {

    public static void main(String[] args) {
        InMemoryStore store = new InMemoryStore();

        CommandDispatcher dispatcher = new CommandDispatcher(
                new SetCommandHandler(store),
                new GetCommandHandler(store),
                new DeleteCommandHandler(store),
                new ExistsCommandHandler(store),
                new DbSizeCommandHandler(store),
                new PingCommandHandler(),
                new ExpireCommandHandler(store),
                new TtlCommandHandler(store),
                new PersistCommandHandler(store)
        );

        RuvexEngine engine = new RuvexEngine(dispatcher);

        engine.execute(new Command(CommandType.SET, "greeting", "hello"));
        CommandResult result = engine.execute(new Command(CommandType.GET, "greeting", null));

        System.out.println(result.getValue()); // hello
    }
}
```

## Configuration

Server configuration is currently set in code; there are no command-line arguments, environment variables or config files.

| Setting | Default | Where | Notes |
|---|---|---|---|
| Port | `6379` | `ServerConfig` | `RuvexServerApplication` uses the no-argument constructor. To change the port, pass a value to `new ServerConfig(int port)` there |
| Maximum message size | 1 MiB | `ServerConfig`, `ClientHandler`, `ProtocolDecoder` | The `maxMessageSize` field exists, but the 1 MiB limit is hardcoded where it is enforced |
| Thread pool | core 5, max 10, queue 100, keep-alive 60 s | `TcpServer` | Hardcoded in the `ThreadPoolExecutor` declaration |

The Python client's tests can be pointed at a different server with `RUVEX_SERVER_HOST` and `RUVEX_SERVER_PORT` (see [Testing](#testing)).

## Testing

**Java** — the CLI module contains the JUnit 5 suite: handler tests, dispatcher tests, and end-to-end integration tests that start a real `TcpServer` on a free port.

```bash
./mvnw test
```

**Python** — the client has unit tests, in-memory mock-server tests and integration tests against the real Java server:

```bash
cd clients/python
python -m unittest discover -s tests -p "test_*.py" -v
```

The real-server tests start the server themselves from the compiled classes (run `./mvnw compile` first). They need a Java 26 executable, found via `RUVEX_JAVA_BIN`, `JAVA_HOME`, `PATH` or `~/.jdks`; if none is found, or the target port is already in use, those tests are skipped. Set `RUVEX_AUTO_START_SERVER=0` to disable auto-start.

`ruvex-core`, `ruvex-protocol`, `ruvex-server`, the Java client and the benchmark module do not have dedicated unit tests yet; the server is exercised through the CLI integration tests and the Python real-server tests.

## Project structure

```
ruvex/
├── LICENSE
├── NOTICE
├── THIRD-PARTY-LICENSES
├── pom.xml                              # Parent POM (packaging: pom)
├── mvnw, mvnw.cmd, .mvn/                # Maven Wrapper
├── ruvex-core/                          # Storage engine
│   └── src/main/java/
│       ├── RuvexCoreApplication.java    # Minimal wiring demo (executes PING)
│       ├── engine/RuvexEngine.java      # Facade over the dispatcher
│       ├── command/                     # Command, CommandType, CommandResult, CommandDispatcher
│       │   └── handler/                 # One handler per command
│       └── storage/                     # Storage interface, InMemoryStore
├── ruvex-protocol/                      # Wire format
│   └── src/main/java/
│       ├── model/                       # ProtocolRequest, ProtocolResponse
│       ├── encoder/ProtocolEncoder.java
│       └── decoder/ProtocolDecoder.java
├── ruvex-server/                        # TCP server
│   └── src/main/java/
│       ├── RuvexServerApplication.java  # Entry point and wiring
│       ├── config/ServerConfig.java
│       └── tcp/                         # TcpServer, ClientHandler
├── ruvex-cli/                           # Interactive CLI (+ JUnit tests)
│   └── src/
│       ├── main/java/io/ruvex/cli/      # Application, parser, dispatcher, handlers, connection, terminal
│       └── test/java/io/ruvex/cli/
├── ruvex-benchmark/                     # Load generator
│   └── src/main/java/io/ruvex/benchmark/  # config, data, runner, worker, workload, metrics, report
└── clients/
    ├── java/                            # ruvex-client (Maven module)
    └── python/                          # ruvex (pip package, tests, examples)
```

## Technical details

**Module separation.** The core engine knows nothing about sockets or JSON, and the protocol module knows nothing about commands or storage. This keeps each part testable on its own and lets the engine be reused with a different transport.

**Command handling.** Each command has its own class implementing `CommandHandler`. `CommandDispatcher` selects a handler with an exhaustive `switch` expression over the `CommandType` enum, so adding an enum value without a handler is a compile error. Handlers return a `CommandResult` instead of throwing for validation problems.

**Storage and expiration.** `InMemoryStore` keeps two `ConcurrentHashMap`s: one for values and one for absolute expiration timestamps in epoch milliseconds. There is no background expiry thread. Expired keys are removed lazily when they are touched by `GET`, `EXISTS`, `EXPIRE`, `TTL` or `PERSIST`, and `DBSIZE` sweeps all expired entries before counting. An expired key that is never accessed stays in memory until one of those operations (or a `DEL`/`SET` on that key) runs. `DEL` does not check expiration, so deleting an expired key that has not been cleaned up yet still reports `1`.

**Concurrency model.** The server uses blocking I/O with one pooled thread per connection for the lifetime of that connection. With a `ThreadPoolExecutor` of 5 core threads, 10 maximum threads and a bounded queue of 100:

- the first 5 connections each get a thread,
- further connections are queued (the socket is accepted, but its requests are not read until a worker is free),
- additional threads, up to 10, are only created once the queue is full,
- connections beyond that are rejected and closed.

Under normal load only 5 connections are served concurrently. A single `InMemoryStore` is shared by all connections.

**Thread-safety scope.** Individual map operations are thread-safe because both maps are `ConcurrentHashMap`s. Operations that touch both maps are not atomic as a unit: lazy cleanup, for example, removes the expiration entry and the data entry in two steps, so a concurrent `SET` or `EXPIRE` on the same key can interleave with it.

**Protocol decoding.** `ProtocolDecoder` validates that the buffer is at least 4 bytes, that the declared length is between 0 and 1 MiB, and that the buffer size equals `length + 4`. It uses a default Jackson `ObjectMapper`, so unknown JSON fields cause a decode failure. A malformed frame, an invalid length, an unknown JSON field or a missing `type` ends the connection without a response; only an unrecognized command name produces an error response and keeps the connection open. A client that disconnects is logged as `Client disconnected.` and does not affect the server.

**Java records.** `Command`, `ProtocolRequest` and `ProtocolResponse` are records, which keeps the data carriers small and immutable.

## Known limitations

- **No persistence.** All data lives in memory and is lost when the server stops.
- **Only string values.** There are no lists, hashes, sets or other data types.
- **No authentication or encryption.** Connections are plain TCP with no access control — do not expose the server to untrusted networks.
- **`maxMessageSize` is not wired up.** `ServerConfig` stores it, but the decoder and `ClientHandler` each use a hardcoded 1 MiB limit.
- **Configuration requires code changes.** The server port, thread pool and benchmark parameters cannot be set from the command line or the environment.
- **Limited concurrency.** Blocking I/O with a small fixed pool (see above).
- **No graceful shutdown.** `TcpServer.stop()` exists, but nothing in `RuvexServerApplication` calls it.
- **Server-side command lookup is locale-sensitive.** The server calls `toUpperCase()` without an explicit locale, so under some default locales (for example Turkish) a lowercase name such as `ping` or `exists` can be reported as an unknown command. The official clients and the CLI send uppercase names, which avoids the problem.
- **Strict request parsing.** A request with an unknown field or without `type` closes the connection instead of returning an error response.
- **CLI input handling.** The CLI reads input with a plain `Scanner`, so there is no line editing, history or completion yet, and keys cannot contain spaces.
- **Benchmark scope.** Only a read (`GET`) workload is available and its parameters are fixed in code.
- **Not Redis-compatible.** Different protocol, different command semantics in places, and a much smaller command set.

## Roadmap

The items below are **not implemented**. They are ideas for future work, not commitments.

- [ ] Unit tests for the storage layer, handlers and protocol codec; tests for the Java client
- [ ] Continuous integration (build and test on every push)
- [ ] Make `maxMessageSize` effective and configurable; configure port and thread pool through CLI arguments or environment variables
- [ ] Background task for proactive removal of expired keys
- [ ] Graceful shutdown (shutdown hook calling `TcpServer.stop()`)
- [ ] Locale-independent command lookup and an error response for malformed requests
- [ ] CLI quality of life: line editing, history and command completion (JLine is already a dependency)
- [ ] Benchmark: `SET` and mixed workloads, configurable parameters
- [ ] Optional persistence (for example snapshotting or an append-only log)
- [ ] Additional commands and data types
- [ ] Authentication and TLS
- [ ] Publish the clients to Maven Central and PyPI

## License

Ruvex is licensed under the [Apache License 2.0](LICENSE). Copyright 2026 Ömer Çıkan. See also [`NOTICE`](NOTICE).

Third-party dependencies are licensed separately under their own terms — see [`THIRD-PARTY-LICENSES`](THIRD-PARTY-LICENSES) for the full list:

| Dependency | License |
|---|---|
| Project Lombok | MIT |
| Jackson (databind, core, annotations) | Apache License 2.0 |
| OpenCSV | Apache License 2.0 |
| JLine | BSD 3-Clause |
| JUnit Jupiter (tests only) | Eclipse Public License 2.0 |