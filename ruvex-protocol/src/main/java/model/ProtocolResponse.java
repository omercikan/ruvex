package model;

public record ProtocolResponse(
        boolean success,
        String value,
        String error
) {
}
