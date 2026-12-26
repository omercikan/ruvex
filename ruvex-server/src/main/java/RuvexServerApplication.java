import aof.AofLog;
import command.CommandDispatcher;
import command.handler.*;
import config.ServerConfig;
import decoder.ProtocolDecoder;
import encoder.ProtocolEncoder;
import engine.RuvexEngine;
import aof.AofLock;
import io.ruvex.persistence.aof.AofManager;
import io.ruvex.persistence.aof.AofRecovery;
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
        AofLock aofLock = new AofLock();
        Path aofPath = Path.of("data", "ruvex.aof");

        try (AofManager aofManager = new AofManager(aofPath, store, aofLock)) {
            AofRecovery recovery = new AofRecovery(store, aofPath);

            recovery.recover();

            RuvexEngine engine = getEngine(store, aofManager, aofLock);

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

    private static RuvexEngine getEngine(InMemoryStore store, AofLog aofLog, AofLock lock) {
        SetCommandHandler setHandler = new SetCommandHandler(store, aofLog, lock);
        GetCommandHandler getHandler = new GetCommandHandler(store);
        DeleteCommandHandler deleteHandler = new DeleteCommandHandler(store, aofLog, lock);
        ExistsCommandHandler existsHandler = new ExistsCommandHandler(store);
        DbSizeCommandHandler dbSizeHandler = new DbSizeCommandHandler(store);
        PingCommandHandler pingHandler = new PingCommandHandler();
        ExpireCommandHandler expireHandler = new ExpireCommandHandler(store, aofLog, lock);
        TtlCommandHandler ttlHandler = new TtlCommandHandler(store);
        PersistCommandHandler persistHandler = new PersistCommandHandler(store, aofLog, lock);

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
