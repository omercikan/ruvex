<p align="center">
  <img width="160" alt="Group 1 (3)" src="https://github.com/user-attachments/assets/4b1a69f4-529e-4450-814e-1d29c92166a9" />
</p>

<h1 align="center">Ruvex</h1>

<p align="center">
  <img src="https://img.shields.io/badge/Java-26-ED8B00?logo=openjdk&logoColor=white" alt="Java 26">
  <img src="https://img.shields.io/badge/Build-Maven%20multi--module-C71A36?logo=apachemaven&logoColor=white" alt="Maven multi-module">
  <img src="https://img.shields.io/badge/Storage-in--memory-4B5563" alt="In-memory storage">
  <img src="https://img.shields.io/badge/Protocol-custom%20TCP%20%2B%20JSON-2563EB" alt="Custom TCP and JSON protocol">
  <img src="https://img.shields.io/badge/Commands-9-16A34A" alt="9 commands">
  <img src="https://img.shields.io/badge/Status-early%20development-F59E0B" alt="Status: early development">
</p>

Ruvex is a lightweight, in-memory key-value store written in Java. It is inspired by Redis but is an independent project with its own architecture, command model, and TCP protocol: clients exchange length-prefixed JSON messages, and Redis clients such as `redis-cli` cannot connect to it.

The project is split into three Maven modules (storage engine, wire protocol, TCP server) so each concern can be read and changed on its own.

> **Status:** early development. The current version provides an in-memory store, key expiration, and a multi-threaded TCP server. It does not yet offer persistence, authentication, or encryption, and is not production-ready. See [Known Limitations](#known-limitations) and the [Roadmap](#roadmap).

## Table of Contents

- [Features](#features)
- [Architecture](#architecture)
- [Technology Stack](#technology-stack)
- [How It Works](#how-it-works)
- [Supported Commands](#supported-commands)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [Usage Examples](#usage-examples)
- [Configuration](#configuration)
- [Technical Details](#technical-details)
- [Known Limitations](#known-limitations)
- [Roadmap](#roadmap)
- [License](#license)

## Features

Everything listed here is implemented in the current source tree.

- In-memory string key-value storage backed by `ConcurrentHashMap`
- Nine commands: `SET`, `GET`, `DEL`, `EXISTS`, `DBSIZE`, `PING`, `EXPIRE`, `TTL`, `PERSIST`
- Per-key expiration with second-level granularity (lazy removal, see [Technical Details](#technical-details))
- Multi-threaded TCP server with a bounded thread pool
- Custom binary framing: 4-byte big-endian length prefix followed by a UTF-8 JSON payload
- Command handlers behind a common `CommandHandler` interface, routed by a central `CommandDispatcher`
- Storage abstracted behind a `Storage` interface (the only implementation is `InMemoryStore`)
- Core engine is independent of networking and the protocol, and can be used directly from Java code

## Architecture

Ruvex is a multi-module Maven project:

| Module | Responsibility | Dependencies |
|---|---|---|
| `ruvex-core` | Storage, command model, command handlers, dispatcher, engine | Lombok (compile-time only) |
| `ruvex-protocol` | Request/response models and the encoder/decoder for the wire format | Jackson Databind |
| `ruvex-server` | TCP server, per-connection handler, server configuration, application entry point | `ruvex-core`, `ruvex-protocol`, Lombok |

`ruvex-core` and `ruvex-protocol` do not depend on each other. The server is the only module that knows both, and it is responsible for translating a `ProtocolRequest` into a `Command` and a `CommandResult` into a `ProtocolResponse`.

```mermaid
graph TD
    server["ruvex-server<br/>TcpServer, ClientHandler, ServerConfig"]
    protocol["ruvex-protocol<br/>ProtocolEncoder, ProtocolDecoder, models"]
    core["ruvex-core<br/>RuvexEngine, CommandDispatcher, handlers, InMemoryStore"]

    server --> protocol
    server --> core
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

## Technology Stack

| Area | Technology |
|---|---|
| Language | Java (compiler source/target set to 26) |
| Build tool | Maven (multi-module, parent artifact `io.ruvex:ruvex:1.0-SNAPSHOT`) |
| Networking | `java.net.ServerSocket` / `Socket` (blocking I/O) |
| Concurrency | `ThreadPoolExecutor`, `ConcurrentHashMap` |
| Serialization | Jackson Databind 2.20.1 |
| Boilerplate reduction | Lombok 1.18.48 (`provided` scope) |

There are no test dependencies and no test sources in the repository at the moment.

## How It Works

### Connection and command flow

1. `TcpServer` opens a `ServerSocket` and accepts connections in a loop.
2. Each accepted socket is wrapped in a `ClientHandler` and submitted to a thread pool. The handler owns that connection until it closes.
3. The handler reads a 4-byte length, then reads exactly that many bytes of JSON.
4. `ProtocolDecoder` turns the frame into a `ProtocolRequest`.
5. The handler maps the request to a `Command`, using the upper-cased command name to look up a `CommandType`.
6. `RuvexEngine` passes the command to `CommandDispatcher`, which selects the matching handler.
7. The handler operates on `InMemoryStore` and returns a `CommandResult`.
8. The result is converted to a `ProtocolResponse`, encoded with `ProtocolEncoder`, and written back to the socket.
9. The handler goes back to step 3 and serves the next request on the same connection.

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

### Wire protocol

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
{"command": "SET", "key": "name", "value": "ruvex"}
```

| Field | Type | Description |
|---|---|---|
| `command` | string | Command name (required) |
| `key` | string | Target key. Not needed for `PING` and `DBSIZE` |
| `value` | string | Value for `SET`, or the number of seconds for `EXPIRE`. Not used by other commands |

**Response**

```json
{"success": true, "value": "OK", "error": null}
```

| Field | Type | Description |
|---|---|---|
| `success` | boolean | `true` if the command was executed, `false` on a validation or unknown-command error |
| `value` | string or null | Result of the command. Always serialized as a string (for example `"1"`, `"true"`, `"-2"`), or `null` |
| `error` | string or null | Error message when `success` is `false` |

Because the server converts every result with `toString()`, numeric and boolean results arrive as JSON strings. Clients must parse them if they need typed values.

## Supported Commands

Command names are matched case-insensitively (see the locale caveat in [Known Limitations](#known-limitations)). Unused parameters are ignored.

| Command | Request fields | Description | Success `value` |
|---|---|---|---|
| `SET` | `key`, `value` | Stores a string. The value is trimmed. Overwriting a key also clears any expiration on it | `"OK"` |
| `GET` | `key` | Returns the value, or `null` if the key does not exist or has expired | the value, or `null` |
| `DEL` | `key` | Deletes a key and its expiration | `"1"` if deleted, `"0"` if not found |
| `EXISTS` | `key` | Checks whether a key exists (expired keys count as missing) | `"true"` or `"false"` |
| `DBSIZE` | none | Number of stored keys, after removing expired ones | key count, for example `"3"` |
| `PING` | none | Health check | `"PONG"` |
| `EXPIRE` | `key`, `value` (seconds) | Sets a time-to-live. The value must be a positive integer and the key must exist | `"true"` if set, `"false"` otherwise |
| `TTL` | `key` | Remaining time-to-live in seconds, rounded up | seconds, `"-1"` if the key has no expiration, `"-2"` if the key does not exist |
| `PERSIST` | `key` | Removes the expiration from a key | `"true"` if an expiration was removed, `"false"` otherwise |

### Errors

| Condition | Response |
|---|---|
| `key` is missing or blank (`SET`, `GET`, `DEL`, `EXISTS`, `EXPIRE`, `TTL`, `PERSIST`) | `success: false`, `error: "Key cannot be empty."` |
| `SET` without a `value` | `success: false`, `error: "Value cannot be null."` |
| `EXPIRE` with a non-numeric `value` | `success: false`, `error: "Expiration time must be a number."` |
| Unrecognized command name | `success: false`, `error: "Unknown command: <name>"` |

## Project Structure

```
ruvex/
├── LICENSE
├── THIRD-PARTY-LICENSES
├── pom.xml                         # Parent POM (packaging: pom)
├── ruvex-core/
│   ├── pom.xml
│   └── src/main/java/
│       ├── RuvexCoreApplication.java        # Small demo entry point (executes PING)
│       ├── engine/
│       │   └── RuvexEngine.java             # Facade over the dispatcher
│       ├── command/
│       │   ├── Command.java                 # Record: type, key, value
│       │   ├── CommandType.java             # Enum of supported commands
│       │   ├── CommandResult.java           # success / value / error
│       │   ├── CommandDispatcher.java       # Routes a command to its handler
│       │   └── handler/                     # One handler per command
│       └── storage/
│           ├── Storage.java                 # Storage interface
│           └── InMemoryStore.java           # ConcurrentHashMap-based implementation
├── ruvex-protocol/
│   ├── pom.xml
│   └── src/main/java/
│       ├── model/
│       │   ├── ProtocolRequest.java         # Record: command, key, value
│       │   └── ProtocolResponse.java        # Record: success, value, error
│       ├── encoder/ProtocolEncoder.java     # Object -> length-prefixed JSON
│       └── decoder/ProtocolDecoder.java     # Length-prefixed JSON -> request
└── ruvex-server/
    ├── pom.xml
    └── src/main/java/
        ├── RuvexServerApplication.java      # Server entry point and wiring
        ├── config/ServerConfig.java         # Port and max message size
        └── tcp/
            ├── TcpServer.java               # Accept loop and thread pool
            └── ClientHandler.java           # Per-connection read/execute/write loop
```

## Getting Started

### Requirements

- JDK 26 (the build sets `maven.compiler.source` and `maven.compiler.target` to `26`)
- Maven

### Clone and build

```bash
git clone https://github.com/omercikan/ruvex.git
cd ruvex
mvn clean install
```

### Run the server

The POMs do not configure an executable JAR or an exec plugin, so the simplest options are:

- Run `RuvexServerApplication` from your IDE (the repository includes IntelliJ IDEA project settings targeting JDK 26), or
- Use the Maven exec plugin from the command line:

```bash
mvn -pl ruvex-server exec:java -Dexec.mainClass=RuvexServerApplication
```

On startup the server prints:

```
Ruvex server started on port 6379
```

### Try the core engine without networking

`RuvexCoreApplication` builds the engine and executes a single `PING`. It is a minimal wiring example and does not print anything.

## Usage Examples

The repository does not ship a client library or a CLI. Since the protocol is just length-prefixed JSON, any language that can open a TCP socket can talk to the server. The two examples below are standalone snippets, not part of the project.

### Java client using `ruvex-protocol`

Requires `ruvex-protocol` (and its Jackson dependency) on the classpath.

```java
import encoder.ProtocolEncoder;
import model.ProtocolRequest;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class RuvexClientExample {

    public static void main(String[] args) throws Exception {
        ProtocolEncoder encoder = new ProtocolEncoder();

        try (Socket socket = new Socket("localhost", 6379)) {
            DataOutputStream out = new DataOutputStream(socket.getOutputStream());
            DataInputStream in = new DataInputStream(socket.getInputStream());

            send(encoder, out, in, new ProtocolRequest("SET", "name", "ruvex"));
            send(encoder, out, in, new ProtocolRequest("GET", "name", null));
            send(encoder, out, in, new ProtocolRequest("EXPIRE", "name", "30"));
            send(encoder, out, in, new ProtocolRequest("TTL", "name", null));
        }
    }

    private static void send(ProtocolEncoder encoder,
                             DataOutputStream out,
                             DataInputStream in,
                             ProtocolRequest request) throws Exception {
        out.write(encoder.encode(request));
        out.flush();

        int length = in.readInt();
        byte[] body = new byte[length];
        in.readFully(body);

        System.out.println(request.command() + " -> "
                + new String(body, StandardCharsets.UTF_8));
    }
}
```

Expected output (the TTL value will vary):

```
SET -> {"success":true,"value":"OK","error":null}
GET -> {"success":true,"value":"ruvex","error":null}
EXPIRE -> {"success":true,"value":"true","error":null}
TTL -> {"success":true,"value":"30","error":null}
```

### Python, no dependencies

```python
import json
import socket
import struct

def recv_exact(sock, n):
    data = b""
    while len(data) < n:
        chunk = sock.recv(n - len(data))
        if not chunk:
            raise ConnectionError("connection closed by server")
        data += chunk
    return data

def send(sock, command, key=None, value=None):
    payload = json.dumps({"command": command, "key": key, "value": value}).encode("utf-8")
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

Expected output:

```
{'success': True, 'value': 'PONG', 'error': None}
{'success': True, 'value': 'OK', 'error': None}
{'success': True, 'value': 'java', 'error': None}
{'success': True, 'value': '1', 'error': None}
{'success': True, 'value': None, 'error': None}
```

### Using the core engine directly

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

Configuration is currently set in code. There are no command-line arguments, environment variables, or config files.

| Setting | Default | Where | Notes |
|---|---|---|---|
| Port | `6379` | `ServerConfig` | `RuvexServerApplication` uses the no-argument constructor. To change the port, pass a value to `ServerConfig(int port)` in `RuvexServerApplication` |
| Maximum message size | 1 MiB (1,048,576 bytes) | `ServerConfig`, `ClientHandler`, `ProtocolDecoder` | See [Known Limitations](#known-limitations): the `maxMessageSize` field exists but the 1 MiB limit is hardcoded where it is enforced |
| Thread pool | core 5, max 10, queue 100, keep-alive 60 s | `TcpServer` | Hardcoded in the `ThreadPoolExecutor` declaration |

The default port is the same as Redis's default port. If a Redis instance is already running on your machine, change the port or stop it first.

## Technical Details

**Module separation.** The core engine knows nothing about sockets or JSON, and the protocol module knows nothing about commands or storage. This keeps each part testable on its own and lets the engine be reused with a different transport.

**Command handling.** Each command has its own class implementing `CommandHandler`. `CommandDispatcher` selects a handler using an exhaustive `switch` expression over the `CommandType` enum, so adding an enum value without a handler is a compile error. Handlers return a `CommandResult` instead of throwing for validation problems.

**Storage and expiration.** `InMemoryStore` keeps two `ConcurrentHashMap`s: one for values and one for absolute expiration timestamps in epoch milliseconds. There is no background expiry thread. Expired keys are removed lazily when they are touched by `GET`, `EXISTS`, `EXPIRE`, `TTL`, or `PERSIST`, and `DBSIZE` sweeps all expired entries before counting. An expired key that is never accessed stays in memory until one of those operations (or a `DEL`/`SET` on that key) runs. `DEL` does not check expiration, so deleting an expired key that has not been cleaned up yet still returns `"1"`.

**Concurrency model.** The server uses blocking I/O with one pooled thread per connection for the lifetime of that connection. A `ThreadPoolExecutor` with 5 core threads, 10 maximum threads, and a bounded queue of 100 means:

- the first 5 connections each get a thread,
- further connections are queued (the socket is accepted, but its requests are not read until a worker is free),
- additional threads, up to 10, are only created once the queue is full,
- connections beyond that are rejected and closed.

Under normal load only 5 connections are served concurrently. The extra threads (up to 10 in total) only start once 100 connections are already waiting, and the 111th simultaneous connection is rejected. A single `InMemoryStore` instance is shared by all connections.

**Thread-safety scope.** Individual map operations are thread-safe because both maps are `ConcurrentHashMap`s. Operations that touch both maps are not atomic as a unit: for example, lazy cleanup removes the expiration entry and the data entry in two separate steps, so a concurrent `SET` or `EXPIRE` on the same key can interleave with it.

**Protocol decoding.** `ProtocolDecoder` validates that the buffer is at least 4 bytes, that the declared length is between 0 and 1 MiB, and that the buffer size equals `length + 4`. It uses a default Jackson `ObjectMapper`, so unknown JSON fields cause a decode failure. A malformed frame, an invalid length, an unknown JSON field, or a missing `command` field ends the connection without a response; only an unrecognized command name produces an error response and keeps the connection open.

**Java records.** `Command`, `ProtocolRequest`, and `ProtocolResponse` are records, which keeps the data carriers small and immutable.

## Known Limitations

- **No persistence.** All data lives in memory and is lost when the server stops.
- **Only string values.** There are no lists, hashes, sets, or other data types.
- **No authentication or encryption.** Connections are plain TCP with no access control.
- **`maxMessageSize` is not wired up.** `ServerConfig` stores it, but the decoder and `ClientHandler` each use a hardcoded 1 MiB limit.
- **Configuration requires code changes.** The port cannot be set from the command line or the environment.
- **Limited concurrency.** Blocking I/O with a small fixed pool (see above).
- **No graceful shutdown.** `TcpServer.stop()` exists, but nothing in `RuvexServerApplication` calls it.
- **Results are stringified.** The server serializes every result value as a string.
- **Command lookup is locale-sensitive.** The server calls `toUpperCase()` without an explicit locale, so under some default locales (for example Turkish) lowercase names such as `ping`, `exists`, or `dbsize` are reported as unknown commands. Sending command names in uppercase avoids this.
- **Client disconnects are logged as errors.** When a client closes its connection, the handler's `EOFException` is rethrown as a `RuntimeException` and printed as a stack trace by the pool thread. The server keeps running.
- **No tests yet.**
- **Not Redis-compatible.** Different protocol, different command semantics in places, and a much smaller command set.

## Roadmap

The items below are **not implemented**. They are ideas for future work, not commitments.

- [ ] Unit tests for the storage layer, handlers, and protocol codec; integration tests for the TCP server
- [ ] Make `maxMessageSize` effective and configurable, and allow port configuration through CLI arguments or environment variables
- [ ] Background task for proactive removal of expired keys
- [ ] Graceful shutdown (shutdown hook calling `TcpServer.stop()`)
- [ ] A small client library and an interactive CLI client
- [ ] Optional persistence (for example snapshotting or an append-only log)
- [ ] Additional commands and data types
- [ ] Typed response values instead of stringified results
- [ ] Authentication

## License

Ruvex is licensed under the Apache License 2.0.
Copyright 2026 Ömer Çıkan.

See the [LICENSE](LICENSE) file for the full license text.

### Third-Party Licenses

Third-party dependencies are licensed separately under their own terms:

| Dependency         | License            |
| ------------------ | ------------------ |
| Project Lombok     | MIT                |
| Jackson components | Apache License 2.0 |

See [`THIRD-PARTY-LICENSES`](THIRD-PARTY-LICENSES) for the full list of dependencies and their license notices.
