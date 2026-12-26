package aof;

import java.io.IOException;

public interface AofLog {

    void appendSet(String key, String value) throws IOException;

    void appendDelete(String key) throws IOException;

    void appendExpire(String key, long expiresAt) throws IOException;

    void appendPersist(String key) throws IOException;

    void checkRewriteCondition() throws IOException;
}