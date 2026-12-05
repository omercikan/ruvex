import aof.AofLog;
import command.CommandDispatcher;
import command.handler.*;
import config.ServerConfig;
import decoder.ProtocolDecoder;
import encoder.ProtocolEncoder;
import engine.RuvexEngine;
import io.ruvex.persistence.aof.AofRecovery;
import io.ruvex.persistence.aof.AofWriter;
import storage.InMemoryStore;
import tcp.TcpServer;

import java.io.IOException;
import java.nio.file.Path;

public class RuvexServerApplication {

    public static void main(String[] args) {

        ServerConfig serverConfig = new ServerConfig();

        // Protocol
        ProtocolDecoder decoder = new ProtocolDecoder();
        ProtocolEncoder encoder = new ProtocolEncoder();

        InMemoryStore store = new InMemoryStore();
        Path aofPath = Path.of("data", "ruvex.aof");

        try (
                AofRecovery recovery = new AofRecovery(store, aofPath);
                AofWriter aofWriter = new AofWriter(aofPath)
        ) {
            recovery.recover();

            RuvexEngine engine = getEngine(store, aofWriter);

            TcpServer tcpServer = new TcpServer(
                    serverConfig,
                    decoder,
                    encoder,
                    engine
            );

            tcpServer.start();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static RuvexEngine getEngine(InMemoryStore store, AofLog aofLog) {
        SetCommandHandler setHandler = new SetCommandHandler(store, aofLog);
        GetCommandHandler getHandler = new GetCommandHandler(store);
        DeleteCommandHandler deleteHandler = new DeleteCommandHandler(store, aofLog);
        ExistsCommandHandler existsHandler = new ExistsCommandHandler(store);
        DbSizeCommandHandler dbSizeHandler = new DbSizeCommandHandler(store);
        PingCommandHandler pingHandler = new PingCommandHandler();
        ExpireCommandHandler expireHandler = new ExpireCommandHandler(store, aofLog);
        TtlCommandHandler ttlHandler = new TtlCommandHandler(store);
        PersistCommandHandler persistHandler = new PersistCommandHandler(store, aofLog);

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

        return new RuvexEngine(dispatcher);
    }
}
