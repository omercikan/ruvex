package io.ruvex.benchmark.metrics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BenchmarkMetrics {

    public static PercentileResult calculatePercentiles(List<Long> latencies) {
        if (latencies.isEmpty()) {
            throw new IllegalArgumentException("Latencies must not be empty");
        }

        List<Long> sortedLatencies = new ArrayList<>(latencies);
        Collections.sort(sortedLatencies);

        double p50 = percentile(sortedLatencies, 0.50);
        double p95 = percentile(sortedLatencies, 0.95);
        double p99 = percentile(sortedLatencies, 0.99);

        return new PercentileResult(
                p50 / 1_000_000.0,
                p95 / 1_000_000.0,
                p99 / 1_000_000.0
        );
    }

    public static double calculateAverageLatency(List<Long> latencies) {
        if (latencies.isEmpty()) {
            throw new IllegalArgumentException("Latencies must not be empty");
        }

        long total = 0;

        for (long latency : latencies) {
            total += latency;
        }

        return (((double) total / latencies.size()) / 1_000_000.0);
    }

    public static double calculateThroughput(int operations, long durationNanos) {
        if (operations <= 0 || durationNanos <= 0) {
            throw new IllegalArgumentException("Operations and duration must be positive");
        }

        double seconds = durationNanos / 1_000_000_000.0;

        return (double) operations / seconds;
    }

    private static long percentile(
            List<Long> sortedLatencies,
            double percentile
    ) {
        if (percentile <= 0 || percentile > 1) {
            throw new IllegalArgumentException("Percentile must be between 0 and 1");
        }

        int index = (int) Math.ceil(percentile * sortedLatencies.size()) - 1;
        return sortedLatencies.get(index);
    }
}
