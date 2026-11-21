package io.ruvex.cli;

import io.ruvex.cli.command.CommandDispatcher;
import io.ruvex.cli.command.handler.*;
import io.ruvex.cli.connection.RuvexConnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CommandDispatcherTest {

    private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    private final PrintStream originalOut = System.out;
    private RuvexConnection connection;
    private CommandDispatcher dispatcher;
    private Map<String, Boolean> executedHandlers;

    @BeforeEach
    void setUp() {
        System.setOut(new PrintStream(outContent));
        connection = new RuvexConnection();
        executedHandlers = new HashMap<>();

        Map<String, CommandHandler> handlers = new HashMap<>();
        String[] commands = {"SET", "GET", "DEL", "EXISTS", "DBSIZE", "EXPIRE", "TTL", "PERSIST"};
        for (String cmd : commands) {
            handlers.put(cmd, parts -> executedHandlers.put(cmd, true));
        }

        dispatcher = new CommandDispatcher(connection, handlers);
    }

    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
    }

    @Test
    @DisplayName("HELP output includes all new commands with descriptions")
    void testHelpOutputIncludesAllCommands() {
        dispatcher.dispatch(new String[]{"HELP"});

        String output = outContent.toString();
        assertTrue(output.contains("CONNECT <host> <port>"));
        assertTrue(output.contains("DISCONNECT"));
        assertTrue(output.contains("PING"));
        assertTrue(output.contains("SET <key> <value>"));
        assertTrue(output.contains("GET <key>"));
        assertTrue(output.contains("DEL <key>"));
        assertTrue(output.contains("EXISTS <key>"));
        assertTrue(output.contains("DBSIZE"));
        assertTrue(output.contains("EXPIRE <key> <seconds>"));
        assertTrue(output.contains("TTL <key>"));
        assertTrue(output.contains("PERSIST <key>"));
        assertTrue(output.contains("HELP"));
        assertTrue(output.contains("EXIT"));
    }

    @Test
    @DisplayName("Unknown command prints friendly error message")
    void testUnknownCommand() {
        dispatcher.dispatch(new String[]{"UNKNOWN_CMD"});

        assertTrue(outContent.toString().contains("Unknown command: UNKNOWN_CMD"));
    }

    @Test
    @DisplayName("Dispatches EXISTS command case-insensitively")
    void testDispatchExistsCaseInsensitive() {
        dispatcher.dispatch(new String[]{"exists", "key1"});
        assertTrue(executedHandlers.getOrDefault("EXISTS", false));

        executedHandlers.clear();
        dispatcher.dispatch(new String[]{"Exists", "key1"});
        assertTrue(executedHandlers.getOrDefault("EXISTS", false));
    }

    @Test
    @DisplayName("Dispatches DBSIZE command case-insensitively")
    void testDispatchDbSizeCaseInsensitive() {
        dispatcher.dispatch(new String[]{"dbsize"});
        assertTrue(executedHandlers.getOrDefault("DBSIZE", false));
    }

    @Test
    @DisplayName("Dispatches EXPIRE command case-insensitively")
    void testDispatchExpireCaseInsensitive() {
        dispatcher.dispatch(new String[]{"expire", "k", "10"});
        assertTrue(executedHandlers.getOrDefault("EXPIRE", false));
    }

    @Test
    @DisplayName("Dispatches TTL command case-insensitively")
    void testDispatchTtlCaseInsensitive() {
        dispatcher.dispatch(new String[]{"ttl", "k"});
        assertTrue(executedHandlers.getOrDefault("TTL", false));
    }

    @Test
    @DisplayName("Dispatches PERSIST command case-insensitively")
    void testDispatchPersistCaseInsensitive() {
        dispatcher.dispatch(new String[]{"persist", "k"});
        assertTrue(executedHandlers.getOrDefault("PERSIST", false));
    }

    @Test
    @DisplayName("PING when disconnected prints friendly notice")
    void testPingWhenDisconnected() {
        dispatcher.dispatch(new String[]{"PING"});

        assertTrue(outContent.toString().contains("Not connected. Use CONNECT first."));
    }
}
