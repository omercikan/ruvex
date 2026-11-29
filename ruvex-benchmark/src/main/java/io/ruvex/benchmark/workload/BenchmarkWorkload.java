package io.ruvex.benchmark.workload;

import io.ruvex.client.RuvexClient;

public interface BenchmarkWorkload {

    void execute(RuvexClient client);
}
