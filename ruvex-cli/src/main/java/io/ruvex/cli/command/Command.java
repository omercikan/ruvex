package io.ruvex.cli.command;

public record Command(
        CommandType type,
        String key,
        String value
) {
}

