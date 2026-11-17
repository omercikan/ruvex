package io.ruvex.cli.command.handler;

import io.ruvex.cli.command.CommandResult;
import io.ruvex.cli.connection.RuvexConnection;
import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public class CommandExecutor {

    private final RuvexConnection connection;

    public void execute(
            Map<String, Object> request,
            String command
    ) {

        try {
            CommandResult result = connection.send(request);

            if (result.success()) {
                System.out.println(result.value());
            } else {
                System.out.println("Error: " + result.error());
            }
        } catch (Exception e) {
            System.out.printf("%s failed: %s%n", command, e.getMessage());
        }

    }
}
