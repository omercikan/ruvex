package io.ruvex.persistence.aof;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import storage.InMemoryStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class AofReaderTest {

    @TempDir
    Path tempDir;

    private InMemoryStore storage;

    @BeforeEach
    void setUp() {
        storage = new InMemoryStore();
    }

    @Test
    void shouldReadAllValidRecords() throws IOException {
        Path path = tempDir.resolve("aof-reader-test.aof");

        Files.writeString(
                path,
                "{\"command\":\"SET\",\"key\":\"name\",\"value\":\"Omer\",\"expiresAt\":null}\n" +
                        "{\"command\":\"DEL\",\"key\":\"name\",\"value\":null,\"expiresAt\":null}\n"
        );

        try (AofReader aofReader = new AofReader(path)) {
            List<AofRecord> records = aofReader.readAll();

            assertEquals(2, records.size());
        }
    }

    @Test
    void shouldIgnoreAndRemoveIncompleteLastRecord() throws IOException {
        Path path = tempDir.resolve("aof-reader-test.aof");

        Files.writeString(
                path,
                "{\"command\":\"SET\",\"key\":\"name\",\"value\":\"Omer\",\"expiresAt\":null}\n" +
                        "{\"command\":\"DEL\",\"key\":\"name\",\"value\":null,\"expiresAt\":null}\n" +
                        "{\"command\":\"SET\",\"key\":\"username\",\"value\":\n"
        );

        try (AofRecovery recovery = new AofRecovery(storage, path)) {
            recovery.recover();
        }

        String content = Files.readString(path);

        assertFalse(content.contains("username"));
        assertTrue(content.contains("\"key\":\"name\""));
    }

    @Test
    void shouldPreserveAllValidRecordsWhenFileEndsWithNewline() throws IOException {
        Path path = tempDir.resolve("aof-reader-test.aof");

        Files.writeString(
                path,
                "{\"command\":\"SET\",\"key\":\"name\",\"value\":\"Omer\",\"expiresAt\":null}\n" +
                        "{\"command\":\"SET\",\"key\":\"project\",\"value\":\"Ruvex\",\"expiresAt\":null}\n");

        try (AofRecovery recovery = new AofRecovery(storage, path)) {
            recovery.recover();
        }

        String content = Files.readString(path);

        assertEquals(2, content.lines().count());
    }

    @Test
    void shouldPreserveLastValidRecordWithoutTrailingNewline() throws IOException {
        Path path = tempDir.resolve("aof-reader-test.aof");

        Files.writeString(
                path,
                "{\"command\":\"SET\",\"key\":\"name\",\"value\":\"Omer\",\"expiresAt\":null}\n" +
                        "{\"command\":\"SET\",\"key\":\"project\",\"value\":\"Ruvex\",\"expiresAt\":null}");

        try (AofRecovery recovery = new AofRecovery(storage, path)) {
            recovery.recover();
        }

        String content = Files.readString(path);

        assertEquals(2, content.lines().count());
    }

    @Test
    void shouldFailRecoveryWhenMiddleRecordIsCorrupted() throws IOException {
        Path path = tempDir.resolve("aof-reader-test.aof");

        Files.writeString(
                path,
                "{\"command\":\"SET\",\"key\":\"name\",\"value\":\"Omer\",\"expiresAt\":null}\n" +
                        "{\"command\":\"SET\",\"key\":\"username\",\"value\":\n" +
                        "{\"command\":\"SET\",\"key\":\"project\",\"value\":\"Ruvex\",\"expiresAt\":null}");


        try (AofRecovery recovery = new AofRecovery(storage, path)) {
            assertThrows(IOException.class, recovery::recover);
        }
    }

    @Test
    void shouldNotModifyFileWhenMiddleRecordIsCorrupted() throws IOException {
        Path path = tempDir.resolve("aof-reader-test.aof");

        Files.writeString(
                path,
                "{\"command\":\"SET\",\"key\":\"name\",\"value\":\"Omer\",\"expiresAt\":null}\n" +
                        "{\"command\":\"SET\",\"key\":\"username\",\"value\":\n" +
                        "{\"command\":\"SET\",\"key\":\"project\",\"value\":\"Ruvex\",\"expiresAt\":null}");


        String originalContent = Files.readString(path);

        try (AofRecovery recovery = new AofRecovery(storage, path)) {
            assertThrows(IOException.class, recovery::recover);
        }

        String content = Files.readString(path);


        assertEquals(originalContent, content);

    }
}
