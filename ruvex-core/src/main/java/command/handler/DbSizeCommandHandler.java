package command.handler;

import command.Command;
import command.CommandResult;
import lombok.RequiredArgsConstructor;
import storage.InMemoryStore;

@RequiredArgsConstructor
public class DbSizeCommandHandler implements CommandHandler {

    private final InMemoryStore store;

    @Override
    public CommandResult execute(Command command) {
        return CommandResult.success(store.size());
    }
}
