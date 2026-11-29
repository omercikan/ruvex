package io.ruvex.benchmark.data;

import io.ruvex.benchmark.config.BenchmarkConfig;
import io.ruvex.client.RuvexClient;

import java.io.IOException;

public class BenchmarkDataLoader {

    private final BenchmarkConfig config;

    public BenchmarkDataLoader(BenchmarkConfig benchmarkConfig) {
        this.config = benchmarkConfig;
    }

    public void load() {
        try (RuvexClient client = new RuvexClient(config.host(), config.port())) {

            for (int i = 0; i < config.keyCount(); i++) {
                client.set(
                        "benchmark-test-key:" + i,
                        "benchmark-test-value:" + i
                );
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to load benchmark data", e);
        }
    }
}
