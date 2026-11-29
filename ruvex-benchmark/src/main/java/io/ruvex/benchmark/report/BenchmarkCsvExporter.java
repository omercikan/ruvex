package io.ruvex.benchmark.report;

import com.opencsv.CSVWriter;
import io.ruvex.benchmark.config.BenchmarkConfig;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;

public class BenchmarkCsvExporter {

    public static void export(BenchmarkReport report, BenchmarkConfig config) {
        File file = new File("benchmark-results.csv");
        boolean hasContent = false;

        if (file.exists() && file.length() > 0) {
            hasContent = true;
        }

        try (
                FileWriter outputFile = new FileWriter(file, true);
                CSVWriter csvWriter = new CSVWriter(outputFile)
        ) {

            String[] header = new String[]{
                    "Client Count",
                    "Key Count",
                    "Timestamp",
                    "Total Operations",
                    "Average Latency",
                    "P50",
                    "P95",
                    "P99",
                    "Throughput"
            };

            if (!hasContent) {
                csvWriter.writeNext(header);
            }

            String[] data = new String[]{
                    String.valueOf(config.clientCount()),
                    String.valueOf(config.keyCount()),
                    String.valueOf(LocalDateTime.now()),
                    String.valueOf(report.totalOperations()),
                    String.valueOf(report.averageLatency()),
                    String.valueOf(report.p50()),
                    String.valueOf(report.p95()),
                    String.valueOf(report.p99()),
                    String.valueOf(report.throughput()),
            };
            csvWriter.writeNext(data);
        } catch (IOException e) {
            throw new RuntimeException("Failed to export benchmark results to CSV", e);
        }
    }
}
