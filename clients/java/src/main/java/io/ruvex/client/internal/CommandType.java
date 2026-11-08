package io.ruvex.client.internal;

public enum CommandType {
    SET,
    GET,
    DEL,
    EXISTS,
    DBSIZE,
    PING,
    EXPIRE,
    TTL,
    PERSIST
}
