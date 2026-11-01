package command.handler;

import command.Command;
import command.CommandResult;

public class PingCommandHandler implements CommandHandler {

    @Override
    public CommandResult execute(Command command) {
        return CommandResult.success("PONG");
    }
}