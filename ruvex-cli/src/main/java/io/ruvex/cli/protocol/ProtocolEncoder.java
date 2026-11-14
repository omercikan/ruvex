package io.ruvex.cli.protocol;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public class ProtocolEncoder {

    public byte[] encode(String message) {
        byte[] payload = message.getBytes(StandardCharsets.UTF_8);

        ByteBuffer buffer = ByteBuffer.allocate(4 + payload.length);
        buffer.order(ByteOrder.BIG_ENDIAN);

        buffer.putInt(payload.length);
        buffer.put(payload);

        return buffer.array();
    }
}
