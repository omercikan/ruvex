package config;

import lombok.Getter;

@Getter
public class ServerConfig {

    private final int port;
    private final int maxMessageSize;

    public ServerConfig() {
        this.port = 6379;
        this.maxMessageSize = 1024 * 1024;
    }

    public ServerConfig(int port, int maxMessageSize) {
        this.port = port;
        this.maxMessageSize = maxMessageSize;
    }

    public ServerConfig(int port) {
        this.port = port;
        this.maxMessageSize = 1024 * 1024;
    }
}
