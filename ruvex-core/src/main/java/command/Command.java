package command;

public record Command(
        CommandType type,
        String key,
        String value
) {
}
