package io.ruvex.client.internal;

import java.io.IOException;
import java.net.Socket;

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

    public Socket getSocket() {
        return socket;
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
