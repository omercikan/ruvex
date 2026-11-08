import command.CommandDispatcher;
import command.handler.*;
import config.ServerConfig;
import decoder.ProtocolDecoder;
import encoder.ProtocolEncoder;
import engine.RuvexEngine;
import storage.InMemoryStore;
import tcp.TcpServer;

public class RuvexServerApplication {

    public static void main(String[] args) {

        ServerConfig serverConfig = new ServerConfig();

        // Protocol
        ProtocolDecoder decoder = new ProtocolDecoder();
        ProtocolEncoder encoder = new ProtocolEncoder();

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

        TcpServer tcpServer = new TcpServer(
                serverConfig,
                decoder,
                encoder,
                engine
        );

        tcpServer.start();
    }
}
