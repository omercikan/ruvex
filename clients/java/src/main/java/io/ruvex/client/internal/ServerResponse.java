package io.ruvex.client.internal;

public record ServerResponse(
        boolean success,
        Object value,
        String error
) {
}
