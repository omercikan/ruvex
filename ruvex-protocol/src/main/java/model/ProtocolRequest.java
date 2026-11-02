package model;

public record ProtocolRequest(
        String command,
        String key,
        String value
) {
}
