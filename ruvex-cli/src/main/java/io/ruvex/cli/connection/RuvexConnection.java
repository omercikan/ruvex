package io.ruvex.cli.connection;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.ruvex.cli.command.CommandResult;
import io.ruvex.cli.protocol.ProtocolDecoder;
import io.ruvex.cli.protocol.ProtocolEncoder;
import lombok.Getter;

import java.io.IOException;
import java.net.Socket;
import java.util.Map;

@Getter
public class RuvexConnection implements AutoCloseable {

    private Socket socket;

    private final ProtocolEncoder encoder = new ProtocolEncoder();
    private final ProtocolDecoder decoder = new ProtocolDecoder();

    private final ObjectMapper mapper = new ObjectMapper();

    public void connect(String host, int port) throws IOException {
        disconnect();

        socket = new Socket(host, port);
    }

    public CommandResult send(Map<String, Object> data) throws IOException {
        if (!isConnected()) {
            throw new IllegalStateException("Not connected to server.");
        }

        String payload = mapper.writeValueAsString(data);

        byte[] encodedMessage = encoder.encode(payload);

        socket.getOutputStream().write(encodedMessage);
        socket.getOutputStream().flush();

        String response = decoder.decode(socket.getInputStream());

        return mapper.readValue(response, CommandResult.class);
    }

    public boolean isConnected() {
        return socket != null
                && socket.isConnected()
                && !socket.isClosed();
    }

    public void disconnect() throws IOException {
        if (isConnected()) {
            socket.close();
            socket = null;

            System.out.println("Disconnected from server.");
        }
    }

    @Override
    public void close() throws Exception {
        disconnect();
    }
}
