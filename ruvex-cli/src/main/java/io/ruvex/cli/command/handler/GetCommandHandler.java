package io.ruvex.cli.command.handler;

import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public class GetCommandHandler implements CommandHandler {

    private final CommandExecutor executor;

    @Override
    public void execute(String[] parts) {
        if (parts.length != 2) {
            System.out.println("Usage: GET <key>");
            return;
        }

        executor.execute(
                Map.of(
                        "type", "GET",
                        "key", parts[1]
                ),
                "GET"
        );
    }
}
