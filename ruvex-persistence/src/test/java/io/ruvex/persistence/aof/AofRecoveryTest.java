
package io.ruvex.persistence.aof;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import storage.InMemoryStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

public class AofRecoveryTest {

    @TempDir
    Path tempDir;

    private InMemoryStore storage;

    @BeforeEach
    void setUp() {
        storage = new InMemoryStore();
    }

    @Test
    void shouldRestoreSetCommand() throws IOException {
        Path path = tempDir.resolve("set-test.aof");

        Files.writeString(
                path,
                "{\"command\":\"SET\",\"key\":\"name\",\"value\":\"Omer\",\"expiresAt\":null}\n"
        );

        try (AofRecovery recovery = new AofRecovery(storage, path)) {
            recovery.recover();
        }

        assertEquals("Omer", storage.get("name"));
    }

    @Test
    void shouldRestoreDeleteCommand() throws IOException {
        Path path = tempDir.resolve("delete-test.aof");

        Files.writeString(
                path,
                "{\"command\":\"SET\",\"key\":\"name\",\"value\":\"Omer\",\"expiresAt\":null}\n" +
                        "{\"command\":\"DEL\",\"key\":\"name\",\"value\":null,\"expiresAt\":null}\n"
        );

        try (AofRecovery recovery = new AofRecovery(storage, path)) {
            recovery.recover();
        }

        assertNull(storage.get("name"));
    }

    @Test
    void shouldRestoreExpireCommand() throws IOException {
        Path path = tempDir.resolve("expire-test.aof");

        Files.writeString(
                path,
                "{\"command\":\"SET\",\"key\":\"name\",\"value\":\"Omer\",\"expiresAt\":null}\n" +
                        "{\"command\":\"EXPIRE\",\"key\":\"name\",\"value\":null,\"expiresAt\":" +
                        (System.currentTimeMillis() + 60_000) + "}\n"
        );

        try (AofRecovery recovery = new AofRecovery(storage, path)) {
            recovery.recover();
        }

        assertTrue(storage.ttl("name") > 0);
        assertTrue(storage.ttl("name") <= 60);
    }

    @Test
    void shouldRestorePersistCommand() throws IOException {
        Path path = tempDir.resolve("persist-test.aof");

        Files.writeString(path,
                "{\"command\":\"SET\",\"key\":\"name\",\"value\":\"Omer\",\"expiresAt\":null}\n" +
                        "{\"command\":\"EXPIRE\",\"key\":\"name\",\"value\":null,\"expiresAt\":" +
                        (System.currentTimeMillis() + 60_000) + "}\n" +
                        "{\"command\":\"PERSIST\",\"key\":\"name\",\"value\":null,\"expiresAt\":null}\n"
        );


        try (AofRecovery recovery = new AofRecovery(storage, path)) {
            recovery.recover();
        }

        assertEquals("Omer", storage.get("name"));
        assertEquals(-1, storage.ttl("name"));
    }
}
