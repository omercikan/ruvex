package io.ruvex.cli;

import io.ruvex.cli.command.CommandDispatcher;
import io.ruvex.cli.command.CommandParser;
import io.ruvex.cli.command.handler.*;
import io.ruvex.cli.connection.RuvexConnection;
import io.ruvex.cli.terminal.CliTerminal;

import java.net.Socket;
import java.util.Map;

public class RuvexCliApplication {

    public static void main(String[] args) {
        CommandParser parser = new CommandParser();

        try (
                CliTerminal terminal = new CliTerminal();
                RuvexConnection connection = new RuvexConnection()
        ) {

            CommandExecutor executor = new CommandExecutor(connection);

            Map<String, CommandHandler> handlers = Map.of(
                    "SET", new SetCommandHandler(executor),
                    "GET", new GetCommandHandler(executor),
                    "DEL", new DelCommandHandler(executor),
                    "EXISTS", new ExistsCommandHandler(executor),
                    "DBSIZE", new DbSizeCommandHandler(executor),
                    "EXPIRE", new ExpireCommandHandler(executor),
                    "TTL", new TtlCommandHandler(executor),
                    "PERSIST", new PersistCommandHandler(executor)
            );

            CommandDispatcher dispatcher = new CommandDispatcher(
                    connection,
                    handlers
            );

            terminal.printBanner();

            while (true) {
                Socket socket = connection.getSocket();
                String connectedText = connection.isConnected() ? String.format("%s:%s>", socket.getInetAddress(), socket.getPort()) : "";

                String line = terminal.readLine(connection.isConnected() ? connectedText : "ruvex> ");

                if (line.isBlank()) {
                    continue;
                }

                String[] parts = parser.parse(line);


                if (parts[0].equalsIgnoreCase("EXIT")) {
                    break;
                }

                dispatcher.dispatch(parts);
            }

        } catch (Exception e) {
            System.err.println("CLI error: " + e.getMessage());
        }
    }
}