package command.handler;

import command.Command;
import command.CommandResult;
import lombok.RequiredArgsConstructor;
import storage.InMemoryStore;

@RequiredArgsConstructor
public class ExpireCommandHandler implements CommandHandler {

    private final InMemoryStore store;

    @Override
    public CommandResult execute(Command command) {
        String key = command.key();

        if (key == null || key.isBlank()) {
            return CommandResult.failure("Key cannot be empty.");
        }

        try {
            long seconds = Long.parseLong(command.value());
            boolean expire = store.expire(key, seconds);

            return CommandResult.success(expire);
        } catch (NumberFormatException e) {
            return CommandResult.failure("Expiration time must be a number.");
        }
    }
}
