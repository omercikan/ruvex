package io.ruvex.cli.protocol;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public class ProtocolDecoder {

    private static final int MAX_MESSAGE_SIZE = 1024 * 1024;

    public String decode(InputStream inputStream) throws IOException {
        byte[] header = inputStream.readNBytes(4);

        if (header.length == 0) {
            throw new EOFException("Connection closed by server.");
        }

        if (header.length != 4) {
            throw new EOFException("Incomplete message header.");
        }

        ByteBuffer buffer = ByteBuffer.wrap(header);
        buffer.order(ByteOrder.BIG_ENDIAN);

        int length = buffer.getInt();

        if (length <= 0 || length > MAX_MESSAGE_SIZE) {
            throw new IOException("Invalid message length: " + length);
        }

        byte[] payload = inputStream.readNBytes(length);

        if (payload.length != length) {
            throw new EOFException("Incomplete message payload.");
        }

        return new String(payload, StandardCharsets.UTF_8);
    }
}
