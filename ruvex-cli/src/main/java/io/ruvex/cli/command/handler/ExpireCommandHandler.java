package io.ruvex.cli.command.handler;

import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public class ExpireCommandHandler implements CommandHandler {

    private final CommandExecutor executor;

    @Override
    public void execute(String[] parts) {
        if (parts.length != 3) {
            System.out.println("Usage: EXPIRE <key> <seconds>");
            return;
        }

        executor.execute(
                Map.of(
                        "type", "EXPIRE",
                        "key", parts[1],
                        "value", parts[2]
                ),
                "EXPIRE"
        );
    }
}
