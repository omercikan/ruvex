package io.ruvex.benchmark;

import io.ruvex.benchmark.config.BenchmarkConfig;
import io.ruvex.benchmark.data.BenchmarkDataLoader;
import io.ruvex.benchmark.report.BenchmarkCsvExporter;
import io.ruvex.benchmark.report.BenchmarkReport;
import io.ruvex.benchmark.runner.BenchmarkRunner;
import io.ruvex.benchmark.workload.GetWorkload;

public class BenchmarkApplication {

    public static void main(String[] args) {
        BenchmarkConfig config = new BenchmarkConfig(
                "localhost",
                6379,
                5,
                10000,
                1000,
                1000
        );

        new BenchmarkDataLoader(config).load();

        GetWorkload getWorkload = new GetWorkload(config.keyCount());

        BenchmarkRunner runner = new BenchmarkRunner(config, getWorkload);
        BenchmarkReport report = runner.run();
        BenchmarkCsvExporter.export(report, config);
    }
}
