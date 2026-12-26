package io.ruvex.persistence.aof;

import aof.AofLock;
import aof.AofLog;
import storage.InMemoryStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class AofManager implements AofLog, AutoCloseable {

    private final Path aofPath;
    private AofWriter writer;
    private final AofRewriter rewriter;
    private final AofLock lock;

    private long lastSize;

    private static final long MIN_AOF_SIZE = 10 * 1024 * 1024;
    private static final double REWRITE_GROWTH_FACTOR = 2.0;

    public AofManager(
            Path aofPath,
            InMemoryStore store,
            AofLock lock
    ) throws IOException {
        this.aofPath = aofPath;
        this.writer = new AofWriter(aofPath);
        this.lock = lock;
        this.rewriter = new AofRewriter(aofPath, store);
        this.lastSize = Files.size(aofPath);
    }

    @Override
    public void appendSet(String key, String value) throws IOException {
        writer.appendSet(key, value);
    }

    @Override
    public void appendDelete(String key) throws IOException {
        writer.appendDelete(key);
    }

    @Override
    public void appendExpire(String key, long expiresAt) throws IOException {
        writer.appendExpire(key, expiresAt);
    }

    @Override
    public void appendPersist(String key) throws IOException {
        writer.appendPersist(key);
    }

    @Override
    public void checkRewriteCondition() throws IOException {
        lock.lock();

        try {
            long currentSize = Files.size(aofPath);

            if (currentSize < MIN_AOF_SIZE) return;
            if (currentSize < lastSize * REWRITE_GROWTH_FACTOR) return;


            try {
                writer.close();

                rewriter.rewrite();
                lastSize = Files.size(aofPath);
            } finally {
                writer = new AofWriter(aofPath, true);
            }
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void close() throws IOException {
        lock.lock();
        try {
            writer.close();
        } finally {
            lock.unlock();
        }
    }
}
