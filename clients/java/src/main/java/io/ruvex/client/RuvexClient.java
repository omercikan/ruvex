package io.ruvex.client;

import io.ruvex.client.exception.RuvexException;
import io.ruvex.client.internal.*;

import java.io.IOException;

public class RuvexClient implements AutoCloseable {

    private final Connection connection;
    private final ProtocolHandler protocolHandler;

    public RuvexClient(String host, int port) throws IOException {
        this.connection = new Connection(host, port);
        this.protocolHandler = new ProtocolHandler(connection.getSocket());
    }

    public void set(String key, String value) {
        Command command = new Command(CommandType.SET, key, value);
        execute(command);
    }

    public String get(String key) {
        Command command = new Command(CommandType.GET, key, null);

        ServerResponse response = execute(command);
        return (String) response.value();
    }

    public boolean delete(String key) {
        Command command = new Command(CommandType.DEL, key, null);

        ServerResponse response = execute(command);
        return ((Number) response.value()).intValue() > 0;
    }

    public boolean exists(String key) {
        Command command = new Command(CommandType.EXISTS, key, null);

        ServerResponse response = execute(command);
        return (Boolean) response.value();
    }

    public long dbSize() {
        Command command = new Command(CommandType.DBSIZE, null, null);

        ServerResponse response = execute(command);
        return ((Number) response.value()).longValue();
    }

    public String ping() {
        Command command = new Command(CommandType.PING, null, null);

        ServerResponse response = execute(command);
        return (String) response.value();
    }

    public long ttl(String key) {
        Command command = new Command(CommandType.TTL, key, null);

        ServerResponse response = execute(command);
        return ((Number) response.value()).longValue();
    }

    public boolean expire(String key, long seconds) {
        Command command = new Command(CommandType.EXPIRE, key, String.valueOf(seconds));

        ServerResponse response = execute(command);
        return (Boolean) response.value();
    }

    public boolean persist(String key) {
        Command command = new Command(CommandType.PERSIST, key, null);

        ServerResponse response = execute(command);
        return (Boolean) response.value();
    }

    @Override
    public void close() throws IOException {
        connection.close();
    }

    private ServerResponse execute(Command command) {
        try {
            protocolHandler.send(command);

            ServerResponse response =
                    protocolHandler.receive(ServerResponse.class);

            if (!response.success()) {
                throw new RuvexException(response.error());
            }

            return response;
        } catch (IOException e) {
            throw new RuvexException(String.format("Failed to send %s command", command.type()), e);
        }
    }
}
