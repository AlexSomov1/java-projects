package com.agregator.aggregator;

import com.agregator.api.ApiSource;
import com.agregator.model.AggregatedRecord;
import com.agregator.storage.DataStorage;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DataAggregator {
    private final List<ApiSource> allSources;
    private final DataStorage storage;

    public DataAggregator(List<ApiSource> allSources, DataStorage storage) {
        this.allSources = allSources;
        this.storage = storage;
    }

    public void aggregateAndSave(List<ApiSource> sourcesToRun,
                                 Map<String, String> queryParams,
                                 Path filePath,
                                 boolean append) {
        List<AggregatedRecord> allRecords = new ArrayList<>();

        for (ApiSource source : sourcesToRun) {
            try {
                System.out.println("Запрос к API: " + source.getName());
                List<AggregatedRecord> records = source.fetch(queryParams);
                allRecords.addAll(records);
                System.out.println("Получено записей: " + records.size());
            } catch (Exception e) {
                System.err.println("Ошибка при опросе " + source.getName() + ": " + e.getMessage());
            }
        }

        if (!allRecords.isEmpty()) {
            try {
                storage.save(allRecords, filePath, append);
                System.out.println("Данные сохранены в: " + filePath.toAbsolutePath());
                System.out.println("Всего записей: " + allRecords.size());
            } catch (Exception e) {
                System.err.println("Ошибка сохранения: " + e.getMessage());
            }
        } else {
            System.out.println("Нет данных для сохранения");
        }
    }

    public void displayFileContent(Path filePath, String sourceFilter) {
        try {
            List<AggregatedRecord> records = storage.load(filePath);
            if (records.isEmpty()) {
                System.out.println("Файл пуст или не найден");
                return;
            }

            List<AggregatedRecord> filtered = (sourceFilter == null || sourceFilter.equalsIgnoreCase("all"))
                    ? records
                    : records.stream().filter(r -> r.source().equalsIgnoreCase(sourceFilter)).toList();

            if (filtered.isEmpty()) {
                System.out.println("В файле нет данных от источника: " + sourceFilter);
                return;
            }

            System.out.println("\nСодержимое " + filePath + (sourceFilter != null ? " [фильтр: " + sourceFilter + "]" : ""));
            System.out.println("─".repeat(20));
            for (AggregatedRecord r : filtered) {
                System.out.println("ID: " + r.id());
                System.out.println("Source: " + r.source());
                System.out.println("Timestamp: " + r.timestamp());
                System.out.println("Data:");
                System.out.println(r.data().toPrettyString());
            }
            System.out.println("Показано записей: " + filtered.size() + " из " + records.size());
        } catch (Exception e) {
            System.err.println("Ошибка чтения: " + e.getMessage());
        }
    }
}