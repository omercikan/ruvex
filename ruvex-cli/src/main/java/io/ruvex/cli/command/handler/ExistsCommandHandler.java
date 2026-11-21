package io.ruvex.cli.command.handler;

import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public class ExistsCommandHandler implements CommandHandler {

    private final CommandExecutor executor;

    @Override
    public void execute(String[] parts) {
        if (parts.length != 2) {
            System.out.println("Usage: EXISTS <key>");
            return;
        }

        executor.execute(
                Map.of(
                        "type", "EXISTS",
                        "key", parts[1]
                ),
                "EXISTS"
        );
    }
}
