package command;

import command.handler.*;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommandDispatcher {

    private final SetCommandHandler setHandler;
    private final GetCommandHandler getHandler;
    private final DeleteCommandHandler deleteHandler;
    private final ExistsCommandHandler existsHandler;
    private final DbSizeCommandHandler dbSizeHandler;
    private final PingCommandHandler pingHandler;
    private final ExpireCommandHandler expireHandler;
    private final TtlCommandHandler ttlHandler;
    private final PersistCommandHandler persistHandler;

    public CommandResult dispatch(Command command) {
        if (command == null || command.type() == null) {
            return CommandResult.failure("Command cannot be null.");
        }

        return switch (command.type()) {
            case SET -> setHandler.execute(command);
            case GET -> getHandler.execute(command);
            case DEL -> deleteHandler.execute(command);
            case EXISTS -> existsHandler.execute(command);
            case DBSIZE -> dbSizeHandler.execute(command);
            case PING -> pingHandler.execute(command);
            case EXPIRE -> expireHandler.execute(command);
            case TTL -> ttlHandler.execute(command);
            case PERSIST -> persistHandler.execute(command);
        };
    }
}
