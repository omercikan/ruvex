package model;

public record ProtocolResponse(
        boolean success,
        Object value,
        String error
) {
}
