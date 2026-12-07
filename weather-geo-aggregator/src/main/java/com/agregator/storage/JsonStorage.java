package com.agregator.storage;

import com.agregator.model.AggregatedRecord;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class JsonStorage implements DataStorage {
    private final ObjectMapper mapper;

    public JsonStorage() {
        this.mapper = new ObjectMapper();
        this.mapper.registerModule(new JavaTimeModule());
        this.mapper.enable(SerializationFeature.INDENT_OUTPUT);
        this.mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Override
    public synchronized void save(List<AggregatedRecord> records, Path filePath, boolean append) throws Exception {
        List<AggregatedRecord> allRecords = new ArrayList<>(records);

        if (append && Files.exists(filePath) && Files.size(filePath) > 0) {
            String content = Files.readString(filePath);
            if (!content.isBlank()) {
                List<AggregatedRecord> existing = mapper.readValue(content, new TypeReference<List<AggregatedRecord>>() {});
                existing.addAll(records);
                allRecords = existing;
            }
        }
        Files.writeString(filePath, mapper.writeValueAsString(allRecords));
    }

    @Override
    public synchronized List<AggregatedRecord> load(Path filePath) throws Exception {
        if (!Files.exists(filePath) || Files.size(filePath) == 0) return List.of();
        String content = Files.readString(filePath);
        return content.isBlank() ? List.of() : mapper.readValue(content, new TypeReference<List<AggregatedRecord>>() {});
    }
}