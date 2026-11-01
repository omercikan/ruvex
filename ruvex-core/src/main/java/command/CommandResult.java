package command;

import lombok.Getter;

@Getter
public final class CommandResult {

    private final boolean success;
    private final Object value;
    private final String error;

    private CommandResult(boolean success, Object value, String error) {
        this.success = success;
        this.value = value;
        this.error = error;
    }

    public static CommandResult success(Object value) {
        return new CommandResult(true, value, null);
    }

    public static CommandResult failure(String error) {
        return new CommandResult(false, null, error);
    }
}
