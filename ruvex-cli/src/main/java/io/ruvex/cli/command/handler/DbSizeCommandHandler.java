package io.ruvex.cli.command.handler;

import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public class DbSizeCommandHandler implements CommandHandler {

    private final CommandExecutor executor;

    @Override
    public void execute(String[] parts) {
        if (parts.length != 1) {
            System.out.println("Usage: DBSIZE");
            return;
        }

        executor.execute(
                Map.of(
                        "type", "DBSIZE"
                ),
                "DBSIZE"
        );
    }
}
