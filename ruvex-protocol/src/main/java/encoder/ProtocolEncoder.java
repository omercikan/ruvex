package encoder;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import model.ProtocolRequest;
import model.ProtocolResponse;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public class ProtocolEncoder {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public byte[] encode(ProtocolRequest request) {
        return encodeMessage(request);
    }

    public byte[] encode(ProtocolResponse response) {
        return encodeMessage(response);
    }

    private byte[] encodeMessage(Object message) {
        try {
            String json = objectMapper.writeValueAsString(message);
            byte[] data = json.getBytes(StandardCharsets.UTF_8);

            ByteBuffer buffer = ByteBuffer.allocate(4 + data.length);
            buffer.putInt(data.length);
            buffer.put(data);

            return buffer.array();
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Failed to encode protocol message.", e);
        }
    }
}
