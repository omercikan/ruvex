package tcp;

import config.ServerConfig;
import decoder.ProtocolDecoder;
import encoder.ProtocolEncoder;
import engine.RuvexEngine;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.*;

public class TcpServer {

    private final ProtocolDecoder decoder;
    private final ProtocolEncoder encoder;
    private final RuvexEngine engine;
    private final ServerConfig config;
    private ServerSocket serverSocket;
    private final ThreadPoolExecutor executorService = new ThreadPoolExecutor(
            5,
            10,
            60,
            TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(100)
    );

    public TcpServer(ServerConfig config, ProtocolDecoder decoder, ProtocolEncoder encoder, RuvexEngine engine) {
        this.config = config;
        this.decoder = decoder;
        this.encoder = encoder;
        this.engine = engine;
    }

    public void start() {
        try {
            serverSocket = new ServerSocket(config.getPort());

            System.out.println("Ruvex server started on port " + config.getPort());

            while (!serverSocket.isClosed()) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client connected: " + clientSocket.getRemoteSocketAddress());

                try {
                    executorService.execute(
                            new ClientHandler(clientSocket, decoder, encoder, engine)
                    );
                } catch (RejectedExecutionException e) {
                    System.out.println("Server is busy. Rejecting client: "
                            + clientSocket.getRemoteSocketAddress());

                    try {
                        clientSocket.close();
                    } catch (IOException ex) {
                        System.err.println("Failed to close rejected client: " + ex.getMessage());
                    }
                }
            }
        } catch (SocketException e) {
            if (serverSocket == null || !serverSocket.isClosed()) {
                throw new RuntimeException("TCP server error", e);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to start Ruvex server", e);
        }
    }

    public void stop() {
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }

            if(!executorService.awaitTermination(10, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }

            executorService.shutdown();

            System.out.println("Ruvex server stopped.");
        } catch (IOException e) {
            throw new RuntimeException("Failed to stop Ruvex server", e);
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
