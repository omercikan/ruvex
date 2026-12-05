package command.handler;

import aof.AofLog;
import command.Command;
import command.CommandResult;
import lombok.RequiredArgsConstructor;
import storage.InMemoryStore;

import java.io.IOException;

@RequiredArgsConstructor
public class DeleteCommandHandler implements CommandHandler {

    private final InMemoryStore store;
    private final AofLog aofLog;

    @Override
    public CommandResult execute(Command command) {
        String key = command.key();

        if (key == null || key.isBlank()) {
            return CommandResult.failure("Key cannot be empty.");
        }

        try {
            aofLog.appendDelete(key);
            boolean deleted = store.delete(key);
            return CommandResult.success(deleted ? 1 : 0);
        } catch (IOException e) {
            return CommandResult.failure("Failed to persist DELETE command.");
        }
    }
}
