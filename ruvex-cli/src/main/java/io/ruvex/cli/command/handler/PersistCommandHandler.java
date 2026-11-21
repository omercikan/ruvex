package io.ruvex.cli.command.handler;

import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public class PersistCommandHandler implements CommandHandler {

    private final CommandExecutor executor;

    @Override
    public void execute(String[] parts) {
        if (parts.length != 2) {
            System.out.println("Usage: PERSIST <key>");
            return;
        }

        executor.execute(
                Map.of(
                        "type", "PERSIST",
                        "key", parts[1]
                ),
                "PERSIST"
        );
    }
}
