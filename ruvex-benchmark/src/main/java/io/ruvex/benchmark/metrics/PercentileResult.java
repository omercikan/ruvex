package io.ruvex.benchmark.metrics;

public record PercentileResult(
        double p50,
        double p95,
        double p99
) {
}
