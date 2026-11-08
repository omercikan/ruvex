package io.ruvex.client.exception;

public class RuvexException extends RuntimeException {

    public RuvexException(String message, Throwable cause) {
        super(message, cause);
    }

    public RuvexException(String message) {
        super(message);
    }
}
