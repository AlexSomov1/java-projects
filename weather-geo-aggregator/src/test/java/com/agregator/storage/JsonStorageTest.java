package com.agregator.storage;

import com.agregator.model.AggregatedRecord;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonStorageTest {

    @TempDir
    Path tempDir;
    private final JsonStorage storage = new JsonStorage();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void saveAndLoad_shouldPersistRecordsCorrectly() throws Exception {
        Path file = tempDir.resolve("data.json");
        AggregatedRecord record = new AggregatedRecord("test_api", mapper.createObjectNode().put("value", 123));

        storage.save(List.of(record), file, false);

        assertTrue(Files.exists(file), "Файл должен быть создан");
        List<AggregatedRecord> loaded = storage.load(file);
        assertEquals(1, loaded.size(), "Должна быть загружена одна запись");
        assertEquals("test_api", loaded.get(0).source());
    }

    @Test
    void saveWithAppend_shouldMergeRecords() throws Exception {
        Path file = tempDir.resolve("append.json");

        storage.save(List.of(new AggregatedRecord("api1", mapper.createObjectNode())), file, false);
        storage.save(List.of(new AggregatedRecord("api2", mapper.createObjectNode())), file, true);

        List<AggregatedRecord> loaded = storage.load(file);

        assertEquals(2, loaded.size(), "Должно быть 2 записи после дозаписи");
        assertTrue(loaded.stream().anyMatch(r -> r.source().equals("api1")));
        assertTrue(loaded.stream().anyMatch(r -> r.source().equals("api2")));
    }

    @Test
    void saveEmptyList_shouldCreateEmptyJsonArray() throws Exception {
        Path file = tempDir.resolve("empty.json");

        storage.save(List.of(), file, false);

        assertTrue(Files.exists(file), "Файл должен быть создан");

        String content = Files.readString(file).trim();

        assertTrue(
                content.equals("[]") || content.matches("\\[\\s*\\]"),
                "Должен быть пустой JSON массив, фактически: " + content
        );

        List<AggregatedRecord> loaded = storage.load(file);
        assertTrue(loaded.isEmpty(), "Загруженный список должен быть пустым");
    }

    @Test
    void loadNonExistentFile_shouldReturnEmptyList() throws Exception {
        List<AggregatedRecord> result = storage.load(tempDir.resolve("missing.json"));
        assertTrue(result.isEmpty(), "Для несуществующего файла должен вернуться пустой список");
    }
}