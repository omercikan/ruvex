package command.handler;

import aof.AofLock;
import aof.AofLog;
import command.Command;
import command.CommandResult;
import lombok.RequiredArgsConstructor;
import storage.InMemoryStore;

import java.io.IOException;

@RequiredArgsConstructor
public class SetCommandHandler implements CommandHandler {

    private final InMemoryStore store;
    private final AofLog aofLog;
    private final AofLock lock;

    @Override
    public CommandResult execute(Command request) {
        String key = request.key();
        String value = request.value();

        if (key == null || key.isBlank()) {
            return CommandResult.failure("Key cannot be empty.");
        }

        if (value == null) {
            return CommandResult.failure("Value cannot be null.");
        }

        lock.lock();
        try {
            aofLog.appendSet(key, value.trim());
            store.set(key, value.trim());

            aofLog.checkRewriteCondition();

            return CommandResult.success("OK");
        } catch (IOException e) {
            return CommandResult.failure("Failed to persist SET command.");
        } finally {
            lock.unlock();
        }
    }
}
