package io.ruvex.benchmark.report;

public record BenchmarkReport(
        int totalOperations,
        double averageLatency,
        double p50,
        double p95,
        double p99,
        double throughput
) {
}
