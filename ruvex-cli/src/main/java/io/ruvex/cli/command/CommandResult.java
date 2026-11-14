package io.ruvex.cli.command;

public record CommandResult(
        boolean success,
        Object value,
        String error
) {
}