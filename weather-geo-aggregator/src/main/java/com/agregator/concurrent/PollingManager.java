package com.agregator.concurrent;

import com.agregator.api.ApiSource;
import com.agregator.model.AggregatedRecord;
import com.agregator.storage.DataStorage;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

public class PollingManager {

    private final int n;
    private final long tSeconds;
    private final DataStorage storage;
    private final ExecutorService taskExecutor;

    private volatile boolean running = false;
    private Thread pollingThread;
    private final Map<ApiSource, Instant> lastFetchTimes = new ConcurrentHashMap<>();

    public PollingManager(int n, long tSeconds, DataStorage storage) {
        this.n = n;
        this.tSeconds = tSeconds;
        this.storage = storage;
        this.taskExecutor = Executors.newFixedThreadPool(n);
    }

    public void startPolling(List<ApiSource> sources, Map<String, String> queryParams, Path filePath, boolean append) {
        if (running) {
            System.out.println("Опрос запущен");
            return;
        }
        running = true;
        System.out.println("Запуск периодического опроса (n=" + n + ", t=" + tSeconds + "с)");

        pollingThread = new Thread(() -> runPollingLoop(sources, queryParams, filePath, append), "Polling-Thread");
        pollingThread.setDaemon(true);
        pollingThread.start();
    }

    private void runPollingLoop(List<ApiSource> sources, Map<String, String> queryParams, Path filePath, boolean append) {
        while (running) {
            List<Future<List<AggregatedRecord>>> futures = new ArrayList<>();
            List<String> sourceNames = new ArrayList<>();

            for (ApiSource source : sources) {
                if (!running) break;
                sourceNames.add(source.getName());
                Future<List<AggregatedRecord>> future = taskExecutor.submit(() ->
                        fetchWithRateLimit(source, queryParams)
                );
                futures.add(future);
            }

            List<AggregatedRecord> batchResults = new ArrayList<>();
            System.out.println("Результаты опроса:");

            for (int i = 0; i < futures.size(); i++) {
                try {
                    if (!running) break;
                    List<AggregatedRecord> results = futures.get(i).get(30, TimeUnit.SECONDS);
                    batchResults.addAll(results);

                    String apiName = i < sourceNames.size() ? sourceNames.get(i) : "unknown";
                    String status = results.isEmpty() ? "нет данных" : results.size() + " записей";
                    System.out.println(apiName + ": " + status);

                } catch (Exception e) {
                    String apiName = i < sourceNames.size() ? sourceNames.get(i) : "unknown";
                    System.out.println(apiName + ": ошибка - " + e.getMessage());
                }
            }

            if (!batchResults.isEmpty() && running) {
                try {
                    storage.save(batchResults, filePath, append);
                    System.out.println("Всего сохранено: " + batchResults.size() + " записей");
                    System.out.println("Файл: " + filePath.getFileName());
                } catch (Exception e) {
                    System.err.println("Ошибка сохранения: " + e.getMessage());
                }
            } else if (running) {
                System.out.println("Нет данных для сохранения");
            }

            if (running) {
                try {
                    System.out.println("Следующий цикл через " + tSeconds + " секунд");
                    Thread.sleep(tSeconds * 1000);
                } catch (InterruptedException e) {
                    break;
                }
            }
        }
    }

    private List<AggregatedRecord> fetchWithRateLimit(ApiSource source, Map<String, String> queryParams) throws Exception {
        Instant now = Instant.now();
        Instant last = lastFetchTimes.get(source);

        if (last != null) {
            long delayMs = Duration.between(last, now).toMillis();
            long waitMs = (tSeconds * 1000) - delayMs;
            if (waitMs > 0) {
                Thread.sleep(waitMs);
            }
        }

        try {
            List<AggregatedRecord> result = source.fetch(queryParams);
            lastFetchTimes.put(source, Instant.now());
            return result;
        } catch (Exception e) {
            System.err.println("Ошибка опроса " + source.getName() + ": " + e.getMessage());
            return List.of();
        }
    }

    public void stop() {
        if (!running) return;
        running = false;
        System.out.println("Остановка опроса");

        if (pollingThread != null && pollingThread.isAlive()) {
            pollingThread.interrupt();
            try {
                pollingThread.join(2000);
            } catch (InterruptedException ignored) {}
        }

        taskExecutor.shutdownNow();
        try {
            if (!taskExecutor.awaitTermination(3, TimeUnit.SECONDS)) {
                System.err.println("Потоки не завершились вовремя");
            }
        } catch (InterruptedException e) {
            taskExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        System.out.println("Опрос остановлен");
    }

    public boolean isRunning() {
        return running;
    }
}