
package command.handler;

import aof.AofLock;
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
    private final AofLock lock;

    @Override
    public CommandResult execute(Command command) {
        String key = command.key();

        if (key == null || key.isBlank()) {
            return CommandResult.failure("Key cannot be empty.");
        }

        lock.lock();
        try {
            long ttl = store.ttl(key);

            if (ttl == -1 || ttl == -2) {
                return CommandResult.success(false);
            }


            aofLog.appendPersist(key);

            boolean isPersist = store.persist(key);

            if(isPersist) {
                aofLog.checkRewriteCondition();
            }

            return CommandResult.success(isPersist);
        } catch (IOException e) {
            return CommandResult.failure("Failed to persist PERSIST command.");
        } finally {
            lock.unlock();
        }
    }
}
