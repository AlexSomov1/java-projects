package com.agregator.storage;

import com.agregator.model.AggregatedRecord;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;

import java.io.FileReader;
import java.io.FileWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class CsvStorage implements DataStorage {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_INSTANT;
    private static final String[] HEADERS = {"id", "source", "timestamp", "data"};
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public synchronized void save(List<AggregatedRecord> records, Path filePath, boolean append) throws Exception {
        if (!append) {
            Files.deleteIfExists(filePath);
        }

        boolean needsHeaders = !Files.exists(filePath) || Files.size(filePath) == 0;

        try (FileWriter fw = new FileWriter(filePath.toFile(), true);
             CSVWriter writer = new CSVWriter(fw)) {

            if (needsHeaders) {
                writer.writeNext(HEADERS);
            }

            for (AggregatedRecord r : records) {
                writer.writeNext(new String[]{
                        r.id(),
                        r.source(),
                        FORMATTER.format(r.timestamp()),
                        r.data().toString().replaceAll("[\\r\\n]+", " ")
                });
            }
        }
    }

    @Override
    public synchronized List<AggregatedRecord> load(Path filePath) throws Exception {
        if (!Files.exists(filePath) || Files.size(filePath) == 0) return List.of();

        List<AggregatedRecord> records = new ArrayList<>();
        try (CSVReader reader = new CSVReader(new FileReader(filePath.toFile()))) {
            String[] nextLine;
            boolean skipHeader = true;
            while ((nextLine = reader.readNext()) != null) {
                if (skipHeader) {
                    skipHeader = false;
                    continue;
                }
                if (nextLine.length >= 4) {
                    records.add(new AggregatedRecord(
                            nextLine[0], nextLine[1], Instant.parse(nextLine[2]), mapper.readTree(nextLine[3])
                    ));
                }
            }
        }
        return records;
    }
}