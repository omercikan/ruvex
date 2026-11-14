package io.ruvex.cli.command;

import io.ruvex.cli.connection.RuvexConnection;
import lombok.RequiredArgsConstructor;

import java.util.Locale;
import java.util.Map;

@RequiredArgsConstructor
public class CommandDispatcher {

    private final RuvexConnection connection;

    public void dispatch(String[] parts) {
        String command = parts.length > 0 ? parts[0].toUpperCase(Locale.ENGLISH) : "";

        switch (command) {
            case "CONNECT" -> connect(parts);
            case "DISCONNECT" -> disconnect();
            case "GET" -> get(parts);
            case "PING" -> ping();
            case "HELP" -> showHelp();
            case "EXIT" -> System.out.println("Exiting Ruvex CLI...");
            default -> System.out.println("Unknown command: " + command);
        }
    }

    public void connect(String[] parts) {
        if (parts.length != 3) {
            System.out.println("Usage: CONNECT <host> <port>");
            return;
        }

        try {
            int port = Integer.parseInt(parts[2]);
            connection.connect(parts[1], port);
        } catch (NumberFormatException e) {
            System.out.println("Invalid port.");
        } catch (Exception e) {
            System.out.println("Connection failed: " + e.getMessage());
        }
    }

    private void disconnect() {
        try {
            connection.disconnect();
        } catch (Exception e) {
            System.out.println("Disconnect failed: " + e.getMessage());
        }
    }

    private void get(String[] parts) {
        if (parts.length != 2) {
            System.out.println("Usage: GET <key>");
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

    private void ping() {
        try {
            if (!connection.isConnected()) {
                System.out.println("Not connected. Use CONNECT first.");
                return;
            }

            CommandResult result = connection.send((Map.of("type", "PING")));


            System.out.println(result.value());
        } catch (Exception e) {
            System.out.println("PING failed: " + e.getMessage());
        }
    }

    private void showHelp() {
        System.out.println("""
                Available commands:
                  CONNECT <host> <port>  Connect to Ruvex server
                  DISCONNECT             Disconnect from server
                  PING                   Check connection status
                  HELP                   Show available commands
                  EXIT                   Exit CLI
                """);
    }
}
