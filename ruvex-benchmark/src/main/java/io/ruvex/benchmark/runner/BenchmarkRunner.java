package io.ruvex.benchmark.runner;

import io.ruvex.benchmark.config.BenchmarkConfig;
import io.ruvex.benchmark.metrics.BenchmarkMetrics;
import io.ruvex.benchmark.metrics.PercentileResult;
import io.ruvex.benchmark.report.BenchmarkReport;
import io.ruvex.benchmark.report.BenchmarkReportPrinter;
import io.ruvex.benchmark.worker.BenchmarkWorker;
import io.ruvex.benchmark.workload.BenchmarkWorkload;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

@RequiredArgsConstructor
public class BenchmarkRunner {

    private final BenchmarkConfig config;
    private final BenchmarkWorkload workload;

    public BenchmarkReport run() {
        ExecutorService executorService =
                Executors.newFixedThreadPool(config.clientCount());

        CountDownLatch warmupReady = new CountDownLatch(config.clientCount());

        CountDownLatch startMeasurement = new CountDownLatch(1);

        List<Future<List<Long>>> futures = new ArrayList<>();

        try {
            int baseOperations = config.totalOperations() / config.clientCount();
            int remainder = config.totalOperations() % config.clientCount();

            int baseWarmup = config.warmupOperations() / config.clientCount();
            int warmupRemainder = config.warmupOperations() % config.clientCount();

            for (int i = 0; i < config.clientCount(); i++) {
                int operations = baseOperations + (i < remainder ? 1 : 0);
                int warmupOperations = baseWarmup + (i < warmupRemainder ? 1 : 0);

                futures.add(executorService.submit(
                        new BenchmarkWorker(
                                operations,
                                warmupOperations,
                                workload,
                                config,
                                warmupReady,
                                startMeasurement
                        )
                ));
            }

            if (!warmupReady.await(1, TimeUnit.MINUTES)) {
                startMeasurement.countDown();
                throw new RuntimeException("Workers failed to complete warm-up in time");
            }

            long startTime = System.nanoTime();


            startMeasurement.countDown();

            List<Long> allLatencies = new ArrayList<>();

            for (Future<List<Long>> future : futures) {
                allLatencies.addAll(future.get());
            }

            long endTime = System.nanoTime();
            long durationNanos = endTime - startTime;

            PercentileResult percentileResult = BenchmarkMetrics.calculatePercentiles(allLatencies);
            double averageLatency = BenchmarkMetrics.calculateAverageLatency(allLatencies);
            double throughput = BenchmarkMetrics.calculateThroughput(allLatencies.size(), durationNanos);

            BenchmarkReport report = new BenchmarkReport(
                    allLatencies.size(),
                    averageLatency,
                    percentileResult.p50(),
                    percentileResult.p95(),
                    percentileResult.p99(),
                    throughput
            );
            BenchmarkReportPrinter.print(report);
            return report;

        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
            throw new RuntimeException("Benchmark interrupted", e);

        } catch (ExecutionException e) {
            executorService.shutdownNow();
            throw new RuntimeException("Benchmark worker failed", e.getCause());

        } finally {
            executorService.shutdown();
        }
    }
}
