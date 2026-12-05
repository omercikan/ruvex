package io.ruvex.cli;

import io.ruvex.cli.command.CommandDispatcher;
import io.ruvex.cli.command.handler.*;
import io.ruvex.cli.connection.RuvexConnection;
import io.ruvex.persistence.aof.AofWriter;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.ServerSocket;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RuvexCliServerIntegrationTest {

    private static tcp.TcpServer server;
    private static Thread serverThread;
    private static int serverPort;

    private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    private final PrintStream originalOut = System.out;

    private static RuvexConnection connection;
    private static CommandDispatcher dispatcher;

    @TempDir
    static Path tempDir;

    private static AofWriter aofWriter = null;

    @BeforeAll
    static void startServerAndConnect() throws Exception {
        aofWriter = new AofWriter(tempDir.resolve("ruvex.aof"));

        serverPort = findFreePort();
        config.ServerConfig serverConfig = new config.ServerConfig(serverPort);
        decoder.ProtocolDecoder decoder = new decoder.ProtocolDecoder();
        encoder.ProtocolEncoder encoder = new encoder.ProtocolEncoder();
        storage.InMemoryStore store = new storage.InMemoryStore();

        command.CommandDispatcher serverDispatcher = new command.CommandDispatcher(
                new command.handler.SetCommandHandler(store, aofWriter),
                new command.handler.GetCommandHandler(store),
                new command.handler.DeleteCommandHandler(store, aofWriter),
                new command.handler.ExistsCommandHandler(store),
                new command.handler.DbSizeCommandHandler(store),
                new command.handler.PingCommandHandler(),
                new command.handler.ExpireCommandHandler(store, aofWriter),
                new command.handler.TtlCommandHandler(store),
                new command.handler.PersistCommandHandler(store, aofWriter)
        );

        engine.RuvexEngine engine = new engine.RuvexEngine(serverDispatcher);
        server = new tcp.TcpServer(serverConfig, decoder, encoder, engine);

        serverThread = new Thread(server::start);
        serverThread.setDaemon(true);
        serverThread.start();

        // Wait briefly for server startup
        Thread.sleep(300);

        connection = new RuvexConnection();
        connection.connect("localhost", serverPort);

        CommandExecutor executor = new CommandExecutor(connection);
        Map<String, CommandHandler> handlers = Map.of(
                "SET", new SetCommandHandler(executor),
                "GET", new GetCommandHandler(executor),
                "DEL", new DelCommandHandler(executor),
                "EXISTS", new ExistsCommandHandler(executor),
                "DBSIZE", new DbSizeCommandHandler(executor),
                "EXPIRE", new ExpireCommandHandler(executor),
                "TTL", new TtlCommandHandler(executor),
                "PERSIST", new PersistCommandHandler(executor)
        );

        dispatcher = new CommandDispatcher(connection, handlers);
    }

    @AfterAll
    static void stopServer() {
        try {
            if (connection != null && connection.isConnected()) {
                connection.disconnect();
            }

            if (server != null) {
                server.stop();
            }

            if (serverThread != null) {
                serverThread.join(1000);
            }


            if (aofWriter != null) {
                aofWriter.close();
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to stop integration test server.", e);
        }

    }

    @BeforeEach
    void captureOut() {
        outContent.reset();
        System.setOut(new PrintStream(outContent));
    }

    @AfterEach
    void restoreOut() {
        System.setOut(originalOut);
    }

    private static int findFreePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    @Test
    @Order(1)
    @DisplayName("PING command returns PONG")
    void testPing() {
        dispatcher.dispatch(new String[]{"PING"});
        assertTrue(outContent.toString().contains("PONG"));
    }

    @Test
    @Order(2)
    @DisplayName("DBSIZE on empty database returns 0")
    void testDbSizeEmpty() {
        dispatcher.dispatch(new String[]{"DBSIZE"});
        assertTrue(outContent.toString().contains("0"));
    }

    @Test
    @Order(3)
    @DisplayName("EXISTS on non-existing key returns false")
    void testExistsNonExisting() {
        dispatcher.dispatch(new String[]{"EXISTS", "user:999"});
        assertTrue(outContent.toString().contains("false"));
    }

    @Test
    @Order(4)
    @DisplayName("SET key and verify with EXISTS and GET")
    void testSetAndExists() {
        dispatcher.dispatch(new String[]{"SET", "user:999", "Alice"});
        outContent.reset();

        dispatcher.dispatch(new String[]{"EXISTS", "user:999"});
        assertTrue(outContent.toString().contains("true"));

        outContent.reset();
        dispatcher.dispatch(new String[]{"GET", "user:999"});
        assertTrue(outContent.toString().contains("Alice"));
    }

    @Test
    @Order(5)
    @DisplayName("DBSIZE after SET returns 1")
    void testDbSizeAfterSet() {
        dispatcher.dispatch(new String[]{"DBSIZE"});
        assertTrue(outContent.toString().contains("1"));
    }

    @Test
    @Order(6)
    @DisplayName("TTL on key without expiration returns -1")
    void testTtlWithoutExpiration() {
        dispatcher.dispatch(new String[]{"TTL", "user:999"});
        assertTrue(outContent.toString().contains("-1"));
    }

    @Test
    @Order(7)
    @DisplayName("EXPIRE sets TTL and returns true")
    void testExpire() {
        dispatcher.dispatch(new String[]{"EXPIRE", "user:999", "120"});
        assertTrue(outContent.toString().contains("true"));
    }

    @Test
    @Order(8)
    @DisplayName("TTL on expiring key returns remaining positive seconds")
    void testTtlWithExpiration() {
        dispatcher.dispatch(new String[]{"TTL", "user:999"});
        String output = outContent.toString().trim();
        long ttl = Long.parseLong(output);
        assertTrue(ttl > 0 && ttl <= 120, "Expected TTL between 1 and 120, got: " + ttl);
    }

    @Test
    @Order(9)
    @DisplayName("EXPIRE with non-numeric value returns server error")
    void testExpireInvalidSeconds() {
        dispatcher.dispatch(new String[]{"EXPIRE", "user:999", "not_a_number"});
        assertTrue(outContent.toString().contains("Error: Expiration time must be a number."));
    }

    @Test
    @Order(10)
    @DisplayName("PERSIST removes TTL from key and returns true")
    void testPersist() {
        dispatcher.dispatch(new String[]{"PERSIST", "user:999"});
        assertTrue(outContent.toString().contains("true"));

        outContent.reset();
        dispatcher.dispatch(new String[]{"TTL", "user:999"});
        assertTrue(outContent.toString().contains("-1"));
    }

    @Test
    @Order(11)
    @DisplayName("PERSIST on key without TTL returns false")
    void testPersistWithoutTtl() {
        dispatcher.dispatch(new String[]{"PERSIST", "user:999"});
        assertTrue(outContent.toString().contains("false"));
    }

    @Test
    @Order(12)
    @DisplayName("EXPIRE on non-existing key returns false")
    void testExpireNonExistingKey() {
        dispatcher.dispatch(new String[]{"EXPIRE", "no:such:key", "60"});
        assertTrue(outContent.toString().contains("false"));
    }

    @Test
    @Order(13)
    @DisplayName("TTL on non-existing key returns -2")
    void testTtlNonExistingKey() {
        dispatcher.dispatch(new String[]{"TTL", "no:such:key"});
        assertTrue(outContent.toString().contains("-2"));
    }

    @Test
    @Order(14)
    @DisplayName("PERSIST on non-existing key returns false")
    void testPersistNonExistingKey() {
        dispatcher.dispatch(new String[]{"PERSIST", "no:such:key"});
        assertTrue(outContent.toString().contains("false"));
    }

    @Test
    @Order(15)
    @DisplayName("DEL removes key and DBSIZE decrements")
    void testDelAndDbSize() {
        dispatcher.dispatch(new String[]{"DEL", "user:999"});
        assertTrue(outContent.toString().contains("1"));

        outContent.reset();
        dispatcher.dispatch(new String[]{"EXISTS", "user:999"});
        assertTrue(outContent.toString().contains("false"));

        outContent.reset();
        dispatcher.dispatch(new String[]{"DBSIZE"});
        assertTrue(outContent.toString().contains("0"));
    }

    @Test
    @Order(16)
    @DisplayName("Invalid command arguments show usage and avoid server round-trip")
    void testInvalidArgsWhileConnected() {
        dispatcher.dispatch(new String[]{"EXISTS"});
        assertTrue(outContent.toString().contains("Usage: EXISTS <key>"));

        outContent.reset();
        dispatcher.dispatch(new String[]{"DBSIZE", "extra"});
        assertTrue(outContent.toString().contains("Usage: DBSIZE"));

        outContent.reset();
        dispatcher.dispatch(new String[]{"EXPIRE", "key"});
        assertTrue(outContent.toString().contains("Usage: EXPIRE <key> <seconds>"));

        outContent.reset();
        dispatcher.dispatch(new String[]{"TTL"});
        assertTrue(outContent.toString().contains("Usage: TTL <key>"));

        outContent.reset();
        dispatcher.dispatch(new String[]{"PERSIST"});
        assertTrue(outContent.toString().contains("Usage: PERSIST <key>"));
    }

    @Test
    @Order(17)
    @DisplayName("DISCONNECT closes session and subsequent commands fail gracefully")
    void testDisconnectAndSubsequentCommands() {
        dispatcher.dispatch(new String[]{"DISCONNECT"});
        assertTrue(outContent.toString().contains("Disconnected from server."));

        outContent.reset();
        dispatcher.dispatch(new String[]{"DBSIZE"});
        assertTrue(outContent.toString().contains("DBSIZE failed: Not connected to server."));

        outContent.reset();
        dispatcher.dispatch(new String[]{"EXISTS", "key"});
        assertTrue(outContent.toString().contains("EXISTS failed: Not connected to server."));
    }
}
