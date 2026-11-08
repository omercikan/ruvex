package io.ruvex.client.internal;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;

public class ProtocolHandler {

    private static final int MAX_MESSAGE_SIZE = 1024 * 1024;

    private final DataInputStream input;
    private final DataOutputStream output;
    private final ObjectMapper objectMapper;

    public ProtocolHandler(Socket socket) throws IOException {
        this.input = new DataInputStream(socket.getInputStream());
        this.output = new DataOutputStream(socket.getOutputStream());
        this.objectMapper = new ObjectMapper();
    }

    public void send(Object message) throws IOException {
        byte[] data = objectMapper.writeValueAsBytes(message);

        if (data.length > MAX_MESSAGE_SIZE) {
            throw new IOException("Message exceeds maximum allowed size");
        }

        output.writeInt(data.length);
        output.write(data);
        output.flush();
    }

    public <T> T receive(Class<T> messageType) throws IOException {
        int length = input.readInt();

        if (length <= 0 || length > MAX_MESSAGE_SIZE) {
            throw new IOException("Invalid message size: " + length);
        }

        byte[] data = new byte[length];
        input.readFully(data);

        return objectMapper.readValue(data, messageType);
    }
}
