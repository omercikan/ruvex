package io.ruvex.cli.command;

import io.ruvex.cli.command.handler.CommandHandler;
import io.ruvex.cli.connection.RuvexConnection;
import lombok.RequiredArgsConstructor;

import java.util.Locale;
import java.util.Map;

@RequiredArgsConstructor
public class CommandDispatcher {

    private final RuvexConnection connection;
    private final Map<String, CommandHandler> handlers;

    public void dispatch(String[] parts) {
        String command = parts.length > 0 ? parts[0].toUpperCase(Locale.ENGLISH) : "";

        switch (command) {
            case "CONNECT" -> connect(parts);
            case "DISCONNECT" -> disconnect();
            case "PING" -> ping();
            case "HELP" -> showHelp();
            case "EXIT" -> System.out.println("Exiting Ruvex CLI...");
            default -> {
                CommandHandler commandHandler = handlers.get(command);

                if (commandHandler == null) {
                    System.out.println("Unknown command: " + command);
                    return;
                }

                commandHandler.execute(parts);
            }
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
                  SET <key> <value>      Set key value
                  GET <key>              Get key value
                  DEL <key>              Delete key
                  EXISTS <key>           Check if key exists
                  DBSIZE                 Get total number of keys
                  EXPIRE <key> <seconds> Set key expiration time
                  TTL <key>              Get remaining time to live
                  PERSIST <key>          Remove key expiration
                  HELP                   Show available commands
                  EXIT                   Exit CLI
                """);
    }
}
