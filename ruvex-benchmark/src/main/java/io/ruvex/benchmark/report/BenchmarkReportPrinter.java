package io.ruvex.benchmark.report;

public class BenchmarkReportPrinter {

    public static void print(BenchmarkReport report) {
        System.out.printf("""
                
                ========== RUVEX BENCHMARK ==========
                Total Operations : %d
                Average Latency  : %.2f ms
                P50              : %.2f ms
                P95              : %.2f ms
                P99              : %.2f ms
                Throughput       : %.2f ops/sec
                =====================================
                """,
                report.totalOperations(),
                report.averageLatency(),
                report.p50(),
                report.p95(),
                report.p99(),
                report.throughput()

        );
    }
}
