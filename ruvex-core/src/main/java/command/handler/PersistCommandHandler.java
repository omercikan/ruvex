
package command.handler;

import aof.AofLog;
import command.Command;
import command.CommandResult;
import lombok.RequiredArgsConstructor;
import storage.InMemoryStore;

import java.io.IOException;

@RequiredArgsConstructor
public class PersistCommandHandler implements CommandHandler {

    private final InMemoryStore store;
    private final AofLog aofLog;

    @Override
    public CommandResult execute(Command command) {
        String key = command.key();

        if (key == null || key.isBlank()) {
            return CommandResult.failure("Key cannot be empty.");
        }

        long ttl = store.ttl(key);

        if (ttl == -1 || ttl == -2) {
            return CommandResult.success(false);
        }


        try {
            aofLog.appendPersist(key);
            return CommandResult.success(store.persist(key));
        } catch (IOException e) {
            return CommandResult.failure("Failed to persist PERSIST command.");
        }
    }
}
