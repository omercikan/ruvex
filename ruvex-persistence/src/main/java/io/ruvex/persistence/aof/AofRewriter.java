package io.ruvex.persistence.aof;

import storage.InMemoryStore;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;

public class AofRewriter {

    private final Path aofPath;
    private final Path tempPath;
    private final InMemoryStore store;

    public AofRewriter(
            Path aofPath,
            InMemoryStore store
    ) {
        this.aofPath = aofPath;
        this.tempPath = aofPath.resolveSibling(
                aofPath.getFileName() + ".tmp"
        );

        this.store = store;
    }

    public void rewrite() throws IOException {
        Map<String, String> data = store.getData();
        Map<String, Long> expirationTimes = store.getExpirationTimes();

        try (AofWriter writer = new AofWriter(tempPath, false)) {

            for (Map.Entry<String, String> entry : data.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue();

                Long expiresAt = expirationTimes.get(key);

                if (expiresAt == null || expiresAt > System.currentTimeMillis()) {
                    AofRecord record = new AofRecord(
                            AofCommand.SET,
                            key,
                            value,
                            expiresAt
                    );

                    writer.append(record);
                }
            }
        }

        try {
            Files.move(
                    tempPath,
                    aofPath,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
            );
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(
                    tempPath,
                    aofPath,
                    StandardCopyOption.REPLACE_EXISTING
            );
        } finally {
            Files.deleteIfExists(tempPath);
        }
    }
}
