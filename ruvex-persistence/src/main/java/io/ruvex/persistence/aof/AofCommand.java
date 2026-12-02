package io.ruvex.persistence.aof;

public enum AofCommand {
    SET,
    DEL,
    EXPIRE,
    PERSIST
}
