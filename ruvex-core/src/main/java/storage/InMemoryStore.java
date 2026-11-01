package storage;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryStore implements Storage {
    private final Map<String, String> data = new ConcurrentHashMap<>();

    @Override
    public void set(String key, String value) {
        data.put(key, value);
    }

    @Override
    public String get(String key) {
        return data.get(key);
    }

    @Override
    public boolean delete(String key) {
        return data.remove(key) != null;
    }

    @Override
    public boolean exists(String key) {
        return data.containsKey(key);
    }

    @Override
    public long size() {
        return data.size();
    }
}
