package storage;

public interface Storage {

    void set(String key, String value);

    String get(String key);

    boolean delete(String key);

    boolean exists(String key);

    long size();

    boolean expire(String key, long seconds);

    boolean expireAt(String key, long expiresAt);

    long ttl(String key);

    boolean persist(String key);
}
