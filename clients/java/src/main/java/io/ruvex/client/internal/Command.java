package io.ruvex.client.internal;

public record Command(
        CommandType type,
        String key,
        String value
) {
}
