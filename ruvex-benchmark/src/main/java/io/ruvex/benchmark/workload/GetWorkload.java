package io.ruvex.benchmark.workload;

import io.ruvex.client.RuvexClient;

import java.util.Random;

public class GetWorkload implements BenchmarkWorkload {

    private final int keyCount;
    private final Random random = new Random();

    public GetWorkload(int keyCount) {
        this.keyCount = keyCount;
    }

    @Override
    public void execute(RuvexClient client) {
        int key = random.nextInt(keyCount);

        client.get("benchmark-test-key:" + key);
    }
}
