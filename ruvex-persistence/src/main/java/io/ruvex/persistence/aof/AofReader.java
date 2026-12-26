package io.ruvex.persistence.aof;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class AofReader  {

    private final ObjectMapper mapper = new ObjectMapper();
    private final Path path;

    public AofReader(Path path) {
        this.path = path;
    }

    public List<AofRecord> readAll() throws IOException {
        List<AofRecord> records = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;

            while ((line = reader.readLine()) != null) {

                try {
                    AofRecord record = mapper.readValue(line, AofRecord.class);
                    records.add(record);
                } catch (JsonProcessingException e) {
                    String nextLine = reader.readLine();

                    if (nextLine == null) {
                        try (RandomAccessFile raf = new RandomAccessFile(this.path.toFile(), "rw")) {
                            long position = raf.length() - 1;

                            while (position >= 0) {
                                raf.seek(position);

                                if (raf.readByte() != '\n') break;

                                position--;
                            }

                            while (position >= 0) {
                                raf.seek(position);

                                if (raf.readByte() == '\n') {
                                    break;
                                }

                                position--;
                            }

                            raf.setLength(position + 1);
                        }
                    } else {
                        throw new IOException("Corrupted AOF record found before end of file.", e);
                    }
                }
            }
        }

        return records;
    }
}
