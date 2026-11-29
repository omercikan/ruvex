package io.ruvex.benchmark.worker;

import io.ruvex.benchmark.config.BenchmarkConfig;
import io.ruvex.benchmark.workload.BenchmarkWorkload;
import io.ruvex.client.RuvexClient;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;

@RequiredArgsConstructor
public class BenchmarkWorker implements Callable<List<Long>> {

    private final int operations;
    private final int warmupOperations;
    private final BenchmarkWorkload workload;
    private final BenchmarkConfig config;
    private final CountDownLatch warmupReady;
    private final CountDownLatch startMeasurement;

    @Override
    public List<Long> call() throws Exception {
        List<Long> latencies = new ArrayList<>();

        try (RuvexClient client = new RuvexClient(config.host(), config.port())) {
            for (int i = 0; i < warmupOperations; i++) {
                workload.execute(client);
            }

            warmupReady.countDown();
            startMeasurement.await();

            for (int i = 0; i < operations; i++) {
                long start = System.nanoTime();

                workload.execute(client);

                long end = System.nanoTime();
                latencies.add(end - start);
            }

            return latencies;
        } finally {
            warmupReady.countDown();
        }
    }
}
