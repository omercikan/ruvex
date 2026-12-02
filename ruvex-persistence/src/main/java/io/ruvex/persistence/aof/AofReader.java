package io.ruvex.persistence.aof;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class AofReader implements AutoCloseable {

    private final ObjectMapper mapper = new ObjectMapper();
    private final BufferedReader reader;

    public AofReader(Path path) throws IOException {
        this.reader = Files.newBufferedReader(path);
    }

    public List<AofRecord> readAll() throws IOException {
        List<AofRecord> records = new ArrayList<>();
        String line;

        while ((line = reader.readLine()) != null) {
            AofRecord record = mapper.readValue(line, AofRecord.class);
            records.add(record);
        }

        return records;
    }

    @Override
    public void close() throws IOException {
        reader.close();
    }
}
