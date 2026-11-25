package io.ruvex.benchmark.config;

public record BenchmarkConfig(
        String host,
        int port,
        int clientCount,
        int totalOperations,
        int warmupOperations,
        int keyCount
) {
    public BenchmarkConfig {
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("Host cannot be null or blank");
        }

        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 1 and 65535");
        }

        if (clientCount < 1) {
            throw new IllegalArgumentException("Client count must be at least 1");
        }

        if (totalOperations < 1) {
            throw new IllegalArgumentException("Total operations must be at least 1");
        }

        if (warmupOperations < 0) {
            throw new IllegalArgumentException("Warmup operations cannot be negative");
        }

        if (keyCount < 1) {
            throw new IllegalArgumentException("Key count must be at least 1");
        }
    }
}
