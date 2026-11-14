package io.ruvex.cli.command.handler;

import io.ruvex.cli.command.CommandResult;
import io.ruvex.cli.connection.RuvexConnection;
import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public class SetCommandHandler implements CommandHandler {

    private final RuvexConnection connection;

    @Override
    public void execute(String[] parts) {
        if (parts.length < 3) {
            System.out.println("Usage: SET <key> <value>");
            return;
        }

        try {
            StringBuilder value = new StringBuilder();

            for (int i = 2; i < parts.length; i++) {
                if (i > 2) {
                    value.append(" ");
                }

                value.append(parts[i]);
            }

            CommandResult result = connection.send(Map.of(
                            "type", "SET",
                            "key", parts[1],
                            "value", value.toString()
                    )
            );

            if (result.success()) {
                System.out.println(result.value());
            } else {
                System.out.println("Error: " + result.error());
            }

        } catch (Exception e) {
            System.out.println("SET failed: " + e.getMessage());
        }
    }
}
