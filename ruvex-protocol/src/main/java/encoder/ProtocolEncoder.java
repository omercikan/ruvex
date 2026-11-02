package encoder;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import model.ProtocolRequest;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public class ProtocolEncoder {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public byte[] encode(ProtocolRequest request) {
        try {
            String json = objectMapper.writeValueAsString(request);

            byte[] data = json.getBytes(StandardCharsets.UTF_8);

            ByteBuffer buffer = ByteBuffer.allocate(4 + data.length);
            buffer.order(ByteOrder.BIG_ENDIAN);

            buffer.putInt(data.length);
            buffer.put(data);

            return buffer.array();

        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Failed to encode protocol request.", e);
        }
    }
}
