package engine;

import command.Command;
import command.CommandDispatcher;
import command.CommandResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RuvexEngine {

    private final CommandDispatcher dispatcher;

    public CommandResult execute(Command command) {
       return dispatcher.dispatch(command);
    }
}
