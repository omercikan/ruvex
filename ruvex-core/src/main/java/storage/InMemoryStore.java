package storage;

import lombok.Getter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryStore implements Storage {

    @Getter
    private final Map<String, String> data = new ConcurrentHashMap<>();

    @Getter
    private final Map<String, Long> expirationTimes = new ConcurrentHashMap<>();

    @Override
    public void set(String key, String value) {
        data.put(key, value);
        expirationTimes.remove(key);
    }

    @Override
    public String get(String key) {
        Long expirationTime = expirationTimes.get(key);

        if (expirationTime != null &&
                expirationTime <= System.currentTimeMillis()) {

            expirationTimes.remove(key, expirationTime);
            data.remove(key);

            return null;
        }

        return data.get(key);
    }

    @Override
    public boolean delete(String key) {
        String removedValue = data.remove(key);
        expirationTimes.remove(key);

        return removedValue != null;
    }

    @Override
    public boolean exists(String key) {
        Long expirationTime = expirationTimes.get(key);

        if (expirationTime != null &&
                expirationTime <= System.currentTimeMillis()) {

            expirationTimes.remove(key, expirationTime);
            data.remove(key);

            return false;
        }

        return data.containsKey(key);
    }

    @Override
    public long size() {
        long currentTime = System.currentTimeMillis();

        expirationTimes.forEach((key, expirationTime) -> {
            if (expirationTime <= currentTime) {
                if (expirationTimes.remove(key, expirationTime)) {
                    data.remove(key);
                }
            }
        });

        return data.size();
    }

    @Override
    public boolean expire(String key, long seconds) {
        if (seconds <= 0 || !exists(key)) return false;

        long expirationTime = System.currentTimeMillis() + (seconds * 1000);

        expirationTimes.put(key, expirationTime);

        return true;
    }

    @Override
    public boolean expireAt(String key, long expiresAt) {
        if (!exists(key)) return false;

        if (expiresAt <= System.currentTimeMillis()) {
            delete(key);
            return true;
        }


        expirationTimes.put(key, expiresAt);
        return true;
    }

    @Override
    public long ttl(String key) {
        if (!exists(key)) {
            return -2;
        }

        Long expirationTime = expirationTimes.get(key);

        if (expirationTime == null) {
            return -1;
        }

        long remainingTime = expirationTime - System.currentTimeMillis();

        if (remainingTime <= 0) {
            expirationTimes.remove(key, expirationTime);
            data.remove(key);
            return -2;
        }

        return (long) Math.ceil(remainingTime / 1000.0);
    }

    @Override
    public boolean persist(String key) {
        Long expiration = expirationTimes.get(key);

        if (expiration == null) {
            return false;
        }

        long currentTime = System.currentTimeMillis();

        if (expiration <= currentTime) {
            expirationTimes.remove(key, expiration);
            data.remove(key);
            return false;
        }

        return expirationTimes.remove(key, expiration);

    }
}
