package io.ruvex.cli.command.handler;

import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public class DelCommandHandler implements CommandHandler {

    private final CommandExecutor executor;

    @Override
    public void execute(String[] parts) {
        if (parts.length != 2) {
            System.out.println("Usage: DEL <key>");
            return;
        }

        executor.execute(
                Map.of(
                        "type", "DEL",
                        "key", parts[1]
                ),
                "DEL"
        );
    }
}
