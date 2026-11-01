package command.handler;

import command.Command;
import command.CommandResult;
import lombok.RequiredArgsConstructor;
import storage.InMemoryStore;

@RequiredArgsConstructor
public class GetCommandHandler implements CommandHandler {

    private final InMemoryStore store;

    @Override
    public CommandResult execute(Command command) {
        String key = command.key();

        if (key == null || key.isBlank()) {
            return CommandResult.failure("Key cannot be empty.");
        }

        String value = store.get(key);

        return CommandResult.success(value);
    }
}
