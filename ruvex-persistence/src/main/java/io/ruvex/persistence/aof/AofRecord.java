package io.ruvex.persistence.aof;

public record AofRecord(
        AofCommand command,
        String key,
        String value,
        Long expiresAt
) {
    public AofRecord {
        if (command == null) {
            throw new IllegalArgumentException("Command cannot be null");
        }

        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Key cannot be null or blank");
        }

        if (command == AofCommand.SET && value == null) {
            throw new IllegalArgumentException("SET command requires a value");
        }

        if (command == AofCommand.EXPIRE && expiresAt == null) {
            throw new IllegalArgumentException("EXPIRE command requires expiresAt");
        }
    }
}
