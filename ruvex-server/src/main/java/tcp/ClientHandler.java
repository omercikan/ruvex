package tcp;

import command.Command;
import command.CommandResult;
import command.CommandType;
import decoder.ProtocolDecoder;
import encoder.ProtocolEncoder;
import engine.RuvexEngine;
import model.ProtocolRequest;
import model.ProtocolResponse;

import java.io.*;
import java.net.Socket;
import java.nio.ByteBuffer;

public class ClientHandler implements Runnable {

    private final Socket clientSocket;
    private DataInputStream input;
    private final DataOutputStream output;
    private final ProtocolDecoder decoder;
    private final ProtocolEncoder encoder;
    private final RuvexEngine engine;

    public ClientHandler(
            Socket clientSocket,
            ProtocolDecoder decoder,
            ProtocolEncoder encoder,
            RuvexEngine engine
    ) throws IOException {
        this.clientSocket = clientSocket;
        this.input = new DataInputStream(clientSocket.getInputStream());
        this.output = new DataOutputStream(clientSocket.getOutputStream());
        this.decoder = decoder;
        this.encoder = encoder;
        this.engine = engine;
    }

    @Override
    public void run() {

        try {
            while (!clientSocket.isClosed()) {
                input = new DataInputStream(clientSocket.getInputStream());

                int length = input.readInt();

                if (length < 0 || length > 1024 * 1024) {
                    throw new IOException("Invalid message length: " + length);
                }

                byte[] jsonBytes = new byte[length];
                input.readFully(jsonBytes);

                ByteBuffer buffer = ByteBuffer.allocate(4 + length);
                buffer.putInt(length);
                buffer.put(jsonBytes);

                ProtocolRequest request = decoder.decode(buffer.array());

                try {
                    CommandResult result = engine.execute(
                            new Command(
                                    CommandType.valueOf(request.command().toUpperCase()),
                                    request.key(),
                                    request.value()
                            )
                    );

                    ProtocolResponse response = new ProtocolResponse(
                            result.isSuccess(),
                            result.getValue() != null ? result.getValue().toString() : null,
                            result.getError()
                    );

                    byte[] responseData = encoder.encode(response);

                    output.write(responseData);
                    output.flush();
                } catch (IllegalArgumentException e) {
                    ProtocolResponse response = new ProtocolResponse(
                            false,
                            null,
                            "Unknown command: " + request.command()
                    );

                    output.write(encoder.encode(response));
                    output.flush();
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            try {
                clientSocket.close();
            } catch (IOException e) {
                System.err.println("Failed to close client socket: " + e.getMessage());
            }
        }
    }
}
