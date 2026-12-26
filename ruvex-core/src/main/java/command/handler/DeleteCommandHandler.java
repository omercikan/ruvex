package command.handler;

import aof.AofLock;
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
    private final AofLock lock;

    @Override
    public CommandResult execute(Command command) {
        String key = command.key();

        if (key == null || key.isBlank()) {
            return CommandResult.failure("Key cannot be empty.");
        }

        lock.lock();
        try {
            aofLog.appendDelete(key);
            boolean deleted = store.delete(key);

            aofLog.checkRewriteCondition();
            return CommandResult.success(deleted ? 1 : 0);
        } catch (IOException e) {
            return CommandResult.failure("Failed to persist DELETE command.");
        } finally {
            lock.unlock();
        }
    }
}
