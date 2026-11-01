package command.handler;

import command.Command;
import command.CommandResult;

public interface CommandHandler {

    CommandResult execute(Command command);

}
