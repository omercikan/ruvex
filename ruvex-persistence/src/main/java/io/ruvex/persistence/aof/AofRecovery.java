package io.ruvex.persistence.aof;

import storage.Storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class AofRecovery implements AutoCloseable {

    private final Storage storage;
    private final AofReader reader;

    public AofRecovery(Storage storage, Path path) throws IOException {
        this.storage = storage;

        if (Files.exists(path)) {
            this.reader = new AofReader(path);
        } else {
            this.reader = null;
        }
    }

    public void recover() throws IOException {
        if (reader == null) return;

        List<AofRecord> records = reader.readAll();

        for (AofRecord record : records) {
            String key = record.key();
            String value = record.value();

            switch (record.command()) {
                case SET -> storage.set(key, value);
                case DEL -> storage.delete(key);
                case EXPIRE -> storage.expireAt(key, record.expiresAt());
                case PERSIST -> storage.persist(key);
            }
        }
    }

    @Override
    public void close() throws IOException {
        if (reader != null) {
            reader.close();
        }
    }
}
