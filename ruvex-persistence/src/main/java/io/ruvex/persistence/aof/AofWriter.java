package io.ruvex.persistence.aof;

import aof.AofLog;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class AofWriter implements AutoCloseable, AofLog {

    private final ObjectMapper mapper = new ObjectMapper();
    private final BufferedWriter writer;

    public AofWriter(Path path) throws IOException {
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }

        this.writer = Files.newBufferedWriter(
                path,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
        );
    }

    public synchronized void append(AofRecord record) throws IOException {
        String json = mapper.writeValueAsString(record);

        writer.write(json);
        writer.newLine();
        writer.flush();
    }

    @Override
    public void close() throws IOException {
        writer.close();
    }

    @Override
    public void appendSet(String key, String value) throws IOException {
        append(new AofRecord(AofCommand.SET, key, value, null));
    }

    @Override
    public void appendDelete(String key) throws IOException {
        append(new AofRecord(AofCommand.DEL, key, null, null));
    }

    @Override
    public void appendExpire(String key, long expiresAt) throws IOException {
        append(new AofRecord(AofCommand.EXPIRE, key, null, expiresAt));
    }

    @Override
    public void appendPersist(String key) throws IOException {
        append(new AofRecord(AofCommand.PERSIST, key, null, null));
    }
}
