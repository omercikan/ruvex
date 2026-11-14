package io.ruvex.cli.command.handler;

import io.ruvex.cli.command.Command;

public interface CommandHandler {

    String execute(Command command);

}
