package io.ruvex.persistence.aof;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class AofWriter implements AutoCloseable {

    private final ObjectMapper mapper = new ObjectMapper();
    private final BufferedWriter writer;

    public AofWriter(Path path) throws IOException {
        this(path, true);
    }

    public AofWriter(Path path, boolean append) throws IOException {
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }

        if (append) {
            this.writer = Files.newBufferedWriter(
                    path,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } else {
            this.writer = Files.newBufferedWriter(
                    path,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING
            );
        }
    }

    public synchronized void append(AofRecord record) throws IOException {
        String json = mapper.writeValueAsString(record);

        writer.write(json);
        writer.newLine();
        writer.flush();
    }

    public void close() throws IOException {
        writer.close();
    }

    public void appendSet(String key, String value) throws IOException {
        append(new AofRecord(AofCommand.SET, key, value, null));
    }

    public void appendDelete(String key) throws IOException {
        append(new AofRecord(AofCommand.DEL, key, null, null));
    }

    public void appendExpire(String key, long expiresAt) throws IOException {
        append(new AofRecord(AofCommand.EXPIRE, key, null, expiresAt));
    }

    public void appendPersist(String key) throws IOException {
        append(new AofRecord(AofCommand.PERSIST, key, null, null));
    }
}
