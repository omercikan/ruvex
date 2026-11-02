package decoder;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import model.ProtocolRequest;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public class ProtocolDecoder {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public ProtocolRequest decode(byte[] data) {
        if (data == null || data.length < 4) {
            throw new IllegalArgumentException("Invalid protocol message");
        }

        ByteBuffer buffer = ByteBuffer.wrap(data);
        buffer.order(ByteOrder.BIG_ENDIAN);

        int length = buffer.getInt();

        if (length < 0 || length > 1024 * 1024 || data.length != length + 4) {
            throw new IllegalArgumentException("Invalid message length");
        }

        byte[] jsonBytes = new byte[length];
        buffer.get(jsonBytes);

        String json = new String(jsonBytes, StandardCharsets.UTF_8);

        try {
            return objectMapper.readValue(json, ProtocolRequest.class);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to decode protocol request", e);
        }
    }
}
