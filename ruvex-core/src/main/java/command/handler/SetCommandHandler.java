package command.handler;

import command.Command;
import command.CommandResult;
import lombok.RequiredArgsConstructor;
import storage.InMemoryStore;

@RequiredArgsConstructor
public class SetCommandHandler implements CommandHandler {

    private final InMemoryStore store;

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

        store.set(key, value.trim());

        return CommandResult.success("OK");
    }
}
