package io.ruvex.client.internal;

import lombok.Getter;

import java.io.IOException;
import java.net.ConnectException;
import java.net.Socket;

@Getter
public class Connection implements AutoCloseable {

    private final Socket socket;

    public Connection(String host, int port) {
        try {
            this.socket = new Socket(host, port);
        } catch (IOException e) {
            throw new RuntimeException(
                    "Could not connect to Ruvex server at " + host + ":" + port,
                    e
            );
        }
    }

    @Override
    public void close() throws IOException {
        try {
            socket.close();
        } catch (IOException e) {
            throw new RuntimeException("Could not close connection", e);
        }
    }
}
