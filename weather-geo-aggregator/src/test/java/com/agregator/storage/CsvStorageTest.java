package com.agregator.storage;

import com.agregator.model.AggregatedRecord;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvStorageTest {

    @TempDir
    Path tempDir;
    private final CsvStorage storage = new CsvStorage();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void saveAndLoad_shouldPersistCsvRecords() throws Exception {
        Path file = tempDir.resolve("data.csv");
        AggregatedRecord record = new AggregatedRecord("test_api", mapper.createObjectNode().put("value", 123));

        storage.save(List.of(record), file, false);

        assertTrue(Files.exists(file), "Файл должен быть создан");
        List<AggregatedRecord> loaded = storage.load(file);
        assertEquals(1, loaded.size(), "Должна быть загружена одна запись");
        assertEquals("test_api", loaded.get(0).source());
    }

    @Test
    void saveWithAppend_shouldNotDuplicateHeaders() throws Exception {
        Path file = tempDir.resolve("append.csv");

        storage.save(List.of(new AggregatedRecord("api1", mapper.createObjectNode())), file, false);
        storage.save(List.of(new AggregatedRecord("api2", mapper.createObjectNode())), file, true);

        List<String> lines = Files.readAllLines(file);

        assertTrue(lines.get(0).contains("id"), "Первая строка должна содержать id");
        assertTrue(lines.get(0).contains("source"), "Первая строка должна содержать source");

        assertEquals(3, lines.size(), "Должно быть 3 строки: заголовок + 2 записи");

        assertTrue(lines.stream().anyMatch(l -> l.contains("api1")), "Должна быть запись api1");
        assertTrue(lines.stream().anyMatch(l -> l.contains("api2")), "Должна быть запись api2");
    }

    @Test
    void saveWithEmptyList_shouldCreateFileWithHeadersOnly() throws Exception {
        Path file = tempDir.resolve("empty.csv");

        storage.save(List.of(), file, false);

        assertTrue(Files.exists(file), "Файл должен быть создан даже для пустого списка");

        List<String> lines = Files.readAllLines(file);

        assertEquals(1, lines.size(), "Должна быть только одна строка с заголовком");

        String header = lines.get(0);
        assertTrue(header.contains("id"), "Заголовок должен содержать id");
        assertTrue(header.contains("source"), "Заголовок должен содержать source");
        assertTrue(header.contains("timestamp"), "Заголовок должен содержать timestamp");
        assertTrue(header.contains("data"), "Заголовок должен содержать data");
    }

    @Test
    void loadMissingOrEmptyFile_shouldReturnEmptyList() throws Exception {
        assertTrue(storage.load(tempDir.resolve("missing.csv")).isEmpty());

        Path emptyFile = tempDir.resolve("empty2.csv");
        Files.writeString(emptyFile, "");
        assertTrue(storage.load(emptyFile).isEmpty());
    }
}