package io.ruvex.cli.command.handler;

import io.ruvex.cli.command.CommandResult;
import io.ruvex.cli.connection.RuvexConnection;
import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public class GetCommandHandler implements CommandHandler {

    private final RuvexConnection connection;

    @Override
    public void execute(String[] parts) {
        if (parts.length != 2) {
            System.out.println("Usage: GET <key>");
            return;
        }

        try {
            CommandResult result = connection.send(Map.of(
                            "type", "GET",
                            "key", parts[1]
                    )
            );

            if (result.success()) {
                System.out.println(result.value());
            } else {
                System.out.println("Error: " + result.error());
            }

        } catch (Exception e) {
            System.out.println("Get failed: " + e.getMessage());
        }
    }
}
