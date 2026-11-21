package io.ruvex.cli;

import io.ruvex.cli.command.handler.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CommandHandlerTest {

    private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    private final PrintStream originalOut = System.out;
    private RecordingCommandExecutor executor;

    static class RecordingCommandExecutor extends CommandExecutor {
        Map<String, Object> lastRequest;
        String lastCommand;
        int callCount = 0;

        RecordingCommandExecutor() {
            super(null);
        }

        @Override
        public void execute(Map<String, Object> request, String command) {
            this.lastRequest = request;
            this.lastCommand = command;
            this.callCount++;
        }
    }

    @BeforeEach
    void setUp() {
        System.setOut(new PrintStream(outContent));
        executor = new RecordingCommandExecutor();
    }

    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
    }

    // --- EXISTS Tests ---

    @Test
    @DisplayName("EXISTS with valid argument dispatches correctly")
    void testExistsValid() {
        ExistsCommandHandler handler = new ExistsCommandHandler(executor);
        handler.execute(new String[]{"EXISTS", "user:123"});

        assertEquals(1, executor.callCount);
        assertEquals("EXISTS", executor.lastCommand);
        assertEquals("EXISTS", executor.lastRequest.get("type"));
        assertEquals("user:123", executor.lastRequest.get("key"));
    }

    @Test
    @DisplayName("EXISTS with insufficient arguments prints usage")
    void testExistsTooFewArgs() {
        ExistsCommandHandler handler = new ExistsCommandHandler(executor);
        handler.execute(new String[]{"EXISTS"});

        assertEquals(0, executor.callCount);
        assertTrue(outContent.toString().trim().contains("Usage: EXISTS <key>"));
    }

    @Test
    @DisplayName("EXISTS with extra arguments prints usage")
    void testExistsTooManyArgs() {
        ExistsCommandHandler handler = new ExistsCommandHandler(executor);
        handler.execute(new String[]{"EXISTS", "key1", "key2"});

        assertEquals(0, executor.callCount);
        assertTrue(outContent.toString().trim().contains("Usage: EXISTS <key>"));
    }

    // --- DBSIZE Tests ---

    @Test
    @DisplayName("DBSIZE with valid argument dispatches correctly")
    void testDbSizeValid() {
        DbSizeCommandHandler handler = new DbSizeCommandHandler(executor);
        handler.execute(new String[]{"DBSIZE"});

        assertEquals(1, executor.callCount);
        assertEquals("DBSIZE", executor.lastCommand);
        assertEquals("DBSIZE", executor.lastRequest.get("type"));
        assertNull(executor.lastRequest.get("key"));
    }

    @Test
    @DisplayName("DBSIZE with unexpected argument prints usage")
    void testDbSizeExtraArgs() {
        DbSizeCommandHandler handler = new DbSizeCommandHandler(executor);
        handler.execute(new String[]{"DBSIZE", "extra"});

        assertEquals(0, executor.callCount);
        assertTrue(outContent.toString().trim().contains("Usage: DBSIZE"));
    }

    // --- EXPIRE Tests ---

    @Test
    @DisplayName("EXPIRE with valid arguments dispatches correctly")
    void testExpireValid() {
        ExpireCommandHandler handler = new ExpireCommandHandler(executor);
        handler.execute(new String[]{"EXPIRE", "session:token", "3600"});

        assertEquals(1, executor.callCount);
        assertEquals("EXPIRE", executor.lastCommand);
        assertEquals("EXPIRE", executor.lastRequest.get("type"));
        assertEquals("session:token", executor.lastRequest.get("key"));
        assertEquals("3600", executor.lastRequest.get("value"));
    }

    @Test
    @DisplayName("EXPIRE with too few arguments prints usage")
    void testExpireTooFewArgs() {
        ExpireCommandHandler handler = new ExpireCommandHandler(executor);
        handler.execute(new String[]{"EXPIRE", "session:token"});

        assertEquals(0, executor.callCount);
        assertTrue(outContent.toString().trim().contains("Usage: EXPIRE <key> <seconds>"));
    }

    @Test
    @DisplayName("EXPIRE with no arguments prints usage")
    void testExpireNoArgs() {
        ExpireCommandHandler handler = new ExpireCommandHandler(executor);
        handler.execute(new String[]{"EXPIRE"});

        assertEquals(0, executor.callCount);
        assertTrue(outContent.toString().trim().contains("Usage: EXPIRE <key> <seconds>"));
    }

    @Test
    @DisplayName("EXPIRE with extra arguments prints usage")
    void testExpireExtraArgs() {
        ExpireCommandHandler handler = new ExpireCommandHandler(executor);
        handler.execute(new String[]{"EXPIRE", "key", "60", "extra"});

        assertEquals(0, executor.callCount);
        assertTrue(outContent.toString().trim().contains("Usage: EXPIRE <key> <seconds>"));
    }

    // --- TTL Tests ---

    @Test
    @DisplayName("TTL with valid argument dispatches correctly")
    void testTtlValid() {
        TtlCommandHandler handler = new TtlCommandHandler(executor);
        handler.execute(new String[]{"TTL", "session:token"});

        assertEquals(1, executor.callCount);
        assertEquals("TTL", executor.lastCommand);
        assertEquals("TTL", executor.lastRequest.get("type"));
        assertEquals("session:token", executor.lastRequest.get("key"));
    }

    @Test
    @DisplayName("TTL with missing key prints usage")
    void testTtlMissingKey() {
        TtlCommandHandler handler = new TtlCommandHandler(executor);
        handler.execute(new String[]{"TTL"});

        assertEquals(0, executor.callCount);
        assertTrue(outContent.toString().trim().contains("Usage: TTL <key>"));
    }

    @Test
    @DisplayName("TTL with extra arguments prints usage")
    void testTtlExtraArgs() {
        TtlCommandHandler handler = new TtlCommandHandler(executor);
        handler.execute(new String[]{"TTL", "key1", "key2"});

        assertEquals(0, executor.callCount);
        assertTrue(outContent.toString().trim().contains("Usage: TTL <key>"));
    }

    // --- PERSIST Tests ---

    @Test
    @DisplayName("PERSIST with valid argument dispatches correctly")
    void testPersistValid() {
        PersistCommandHandler handler = new PersistCommandHandler(executor);
        handler.execute(new String[]{"PERSIST", "session:token"});

        assertEquals(1, executor.callCount);
        assertEquals("PERSIST", executor.lastCommand);
        assertEquals("PERSIST", executor.lastRequest.get("type"));
        assertEquals("session:token", executor.lastRequest.get("key"));
    }

    @Test
    @DisplayName("PERSIST with missing key prints usage")
    void testPersistMissingKey() {
        PersistCommandHandler handler = new PersistCommandHandler(executor);
        handler.execute(new String[]{"PERSIST"});

        assertEquals(0, executor.callCount);
        assertTrue(outContent.toString().trim().contains("Usage: PERSIST <key>"));
    }

    @Test
    @DisplayName("PERSIST with extra arguments prints usage")
    void testPersistExtraArgs() {
        PersistCommandHandler handler = new PersistCommandHandler(executor);
        handler.execute(new String[]{"PERSIST", "key1", "key2"});

        assertEquals(0, executor.callCount);
        assertTrue(outContent.toString().trim().contains("Usage: PERSIST <key>"));
    }
}
