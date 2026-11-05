import command.Command;
import command.CommandDispatcher;
import command.CommandType;
import command.handler.*;
import engine.RuvexEngine;
import storage.InMemoryStore;

public class RuvexCoreApplication {

    public static void main(String[] args) {

        InMemoryStore store = new InMemoryStore();

        SetCommandHandler setHandler = new SetCommandHandler(store);
        GetCommandHandler getHandler = new GetCommandHandler(store);
        DeleteCommandHandler deleteHandler = new DeleteCommandHandler(store);
        ExistsCommandHandler existsHandler = new ExistsCommandHandler(store);
        DbSizeCommandHandler dbSizeHandler = new DbSizeCommandHandler(store);
        PingCommandHandler pingHandler = new PingCommandHandler();
        ExpireCommandHandler expireHandler = new ExpireCommandHandler(store);
        TtlCommandHandler ttlHandler = new TtlCommandHandler(store);
        PersistCommandHandler persistHandler = new PersistCommandHandler(store);

        CommandDispatcher dispatcher = new CommandDispatcher(
                setHandler,
                getHandler,
                deleteHandler,
                existsHandler,
                dbSizeHandler,
                pingHandler,
                expireHandler,
                ttlHandler,
                persistHandler
        );

        RuvexEngine engine = new RuvexEngine(dispatcher);

        var result = engine.execute(
                new Command(CommandType.PING, null, null)
        );
    }
}
