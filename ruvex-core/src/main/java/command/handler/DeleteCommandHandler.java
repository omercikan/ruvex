package command.handler;

import command.Command;
import command.CommandResult;
import lombok.RequiredArgsConstructor;
import storage.InMemoryStore;

@RequiredArgsConstructor
public class DeleteCommandHandler implements CommandHandler {

    private final InMemoryStore store;

    @Override
    public CommandResult execute(Command command) {
        String key = command.key();

        if (key == null || key.isBlank()) {
            return CommandResult.failure("Key cannot be empty.");
        }

        boolean deleted = store.delete(key);

        return CommandResult.success(deleted ? 1 : 0);
    }
}
