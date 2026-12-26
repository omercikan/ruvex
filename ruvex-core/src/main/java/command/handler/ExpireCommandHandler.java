
package command.handler;

import aof.AofLock;
import aof.AofLog;
import command.Command;
import command.CommandResult;
import lombok.RequiredArgsConstructor;
import storage.InMemoryStore;

import java.io.IOException;

@RequiredArgsConstructor
public class ExpireCommandHandler implements CommandHandler {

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
            long seconds = Long.parseLong(command.value());
            long expiresAt = Math.addExact(
                    System.currentTimeMillis(),
                    Math.multiplyExact(seconds, 1000L)
            );

            aofLog.appendExpire(key, expiresAt);
            boolean expired = store.expireAt(key, expiresAt);

            aofLog.checkRewriteCondition();

            return CommandResult.success(expired);

        } catch (NumberFormatException e) {
            return CommandResult.failure("Expiration time must be a number.");
        } catch (ArithmeticException e) {
            return CommandResult.failure("Expiration time is out of range.");
        } catch (IOException e) {
            return CommandResult.failure("Failed to persist EXPIRE command.");
        } finally {
            lock.unlock();
        }
    }
}
