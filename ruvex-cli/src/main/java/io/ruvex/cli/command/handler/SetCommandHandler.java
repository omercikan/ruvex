package io.ruvex.cli.command.handler;

import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public class SetCommandHandler implements CommandHandler {

    private final CommandExecutor executor;

    @Override
    public void execute(String[] parts) {
        if (parts.length < 3) {
            System.out.println("Usage: SET <key> <value>");
            return;
        }

        StringBuilder value = new StringBuilder();

        for (int i = 2; i < parts.length; i++) {
            if (i > 2) {
                value.append(" ");
            }

            value.append(parts[i]);
        }

        executor.execute(
                Map.of(
                        "type", "SET",
                        "key", parts[1],
                        "value", value.toString()
                ),
                "SET"
        );
    }
}
