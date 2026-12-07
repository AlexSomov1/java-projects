package com.agregator;

import com.agregator.aggregator.DataAggregator;
import com.agregator.api.*;
import com.agregator.storage.*;
import com.agregator.concurrent.PollingManager;

import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

public class App {
    private static PollingManager currentPollingManager = null;

    public static void main(String[] args) {
        List<ApiSource> allSources = List.of(
                new WeatherSource(),
                new EarthquakeSource(),
                new AirQualitySource()
        );

        if (args.length > 0) {
            runAutoMode(allSources, args);
        } else {
            runInteractiveMode(allSources);
        }
    }

    static void runAutoMode(List<ApiSource> allSources, String[] args) {
        Map<String, String> params = parseArgs(args);

        List<String> apiNames = Arrays.asList(params.getOrDefault("apis", "all").split(","));
        String format = params.getOrDefault("format", "json");
        String fileName = params.getOrDefault("file", "output/auto_data." + format);
        boolean append = "true".equalsIgnoreCase(params.getOrDefault("append", "false"));

        int n = Integer.parseInt(params.getOrDefault("n", "3"));
        long t = Long.parseLong(params.getOrDefault("t", "5"));
        boolean periodic = "true".equalsIgnoreCase(params.getOrDefault("periodic", "false"));

        List<ApiSource> selected = filterSources(allSources, apiNames);
        if (selected.isEmpty()) {
            System.err.println("Не найдено API по именам: " + apiNames);
            return;
        }

        DataStorage storage = "csv".equalsIgnoreCase(format) ? new CsvStorage() : new JsonStorage();

        if (periodic) {
            PollingManager manager = new PollingManager(n, t, storage);
            currentPollingManager = manager;
            manager.startPolling(selected, Map.of(), Path.of(fileName), append);
            System.out.println("Опрос запущен");
            try {
                Thread.currentThread().join();
            } catch (InterruptedException e) {
                manager.stop();
            }
        } else {
            DataAggregator aggregator = new DataAggregator(allSources, storage);
            System.out.println("Автоматический режим, API: " +
                    selected.stream().map(ApiSource::getName)
                            .collect(Collectors.joining(", ")) + " Формат: " + format);
            aggregator.aggregateAndSave(selected, Map.of(), Path.of(fileName), append);
        }
    }

    static void runInteractiveMode(List<ApiSource> allSources) {
        Scanner scanner = new Scanner(System.in);
        DataStorage storage = new JsonStorage();
        DataAggregator aggregator = new DataAggregator(allSources, storage);

        System.out.println("АГРЕГАТОР ДАННЫХ ИЗ REST API (Weather & Geo)");

        while (true) {
            System.out.println("Функции:");
            System.out.println("1. Однократный сбор данных и сохранение");
            System.out.println("2. Запустить периодический опрос");
            System.out.println("3. Остановить опрос");
            System.out.println("4. Просмотр файла");
            System.out.println("0. Выход");
            System.out.print("Выберите действие: ");

            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1" -> collectAndSave(aggregator, allSources, scanner);
                    case "2" -> startPeriodicPolling(allSources, scanner);
                    case "3" -> {
                        if (currentPollingManager != null) {
                            currentPollingManager.stop();
                            currentPollingManager = null;
                        } else {
                            System.out.println("Опрос не запущен");
                        }
                    }
                    case "4" -> viewFile(scanner);
                    case "0" -> {
                        if (currentPollingManager != null) {
                            currentPollingManager.stop();
                            currentPollingManager = null;
                        }
                        System.out.println("Выход");
                        scanner.close();
                        return;
                    }
                    default -> System.out.println("Неверный выбор");
                }
            } catch (Exception e) {
                System.err.println("Ошибка: " + e.getMessage());
            }
        }
    }

    static void collectAndSave(DataAggregator aggregator, List<ApiSource> allSources, Scanner scanner) {
        List<ApiSource> selected = interactiveApiSelection(allSources, scanner);

        System.out.print("Формат файла (json/csv) [json]: ");
        String format = scanner.nextLine().trim().toLowerCase();
        if (!format.equals("csv")) format = "json";

        System.out.print("Имя файла [output/data." + format + "]: ");
        String fileName = scanner.nextLine().trim();
        if (fileName.isEmpty()) fileName = "output/data." + format;

        System.out.print("Режим: 1-создать новый, 2-дозаписать [1]: ");
        boolean append = "2".equals(scanner.nextLine().trim());

        DataStorage storage = "csv".equals(format) ? new CsvStorage() : new JsonStorage();
        DataAggregator newAggregator = new DataAggregator(selected, storage);
        newAggregator.aggregateAndSave(selected, Map.of(), Path.of(fileName), append);
    }

    static void startPeriodicPolling(List<ApiSource> allSources, Scanner scanner) {
        if (currentPollingManager != null && currentPollingManager.isRunning()) {
            System.out.println("Опрос уже запущен");
            return;
        }

        System.out.println("\nДоступные API:");
        for (int i = 0; i < allSources.size(); i++) {
            System.out.printf("%d. %s%n", i + 1, allSources.get(i).getName());
        }
        System.out.print("Введите номера через запятую (или 'all'): ");
        String input = scanner.nextLine().trim();

        List<ApiSource> selected;
        if (input.equalsIgnoreCase("all")) {
            selected = allSources;
        } else {
            selected = new ArrayList<>();
            for (String part : input.split(",")) {
                try {
                    int idx = Integer.parseInt(part.trim()) - 1;
                    if (idx >= 0 && idx < allSources.size()) selected.add(allSources.get(idx));
                } catch (NumberFormatException ignored) {}
            }
            if (selected.isEmpty()) selected = allSources;
        }

        System.out.print("Интервал t (секунд) [5]: ");
        long t = parseLong(scanner.nextLine().trim(), 5);
        System.out.print("Макс. потоков n [3]: ");
        int n = parseInt(scanner.nextLine().trim(), 3);

        DataStorage storage = new JsonStorage();
        PollingManager manager = new PollingManager(n, t, storage);
        currentPollingManager = manager;
        manager.startPolling(selected, Map.of(), Path.of("output/periodic_data.json"), true);
        System.out.println("Опрос запущен. Введите '3' для остановки.");
    }

    static List<ApiSource> interactiveApiSelection(List<ApiSource> allSources, Scanner scanner) {
        System.out.println("\nДоступные API:");
        for (int i = 0; i < allSources.size(); i++) {
            System.out.printf("%d. %s%n", i + 1, allSources.get(i).getName());
        }
        System.out.print("Введите номера через запятую (или 'all'): ");
        String input = scanner.nextLine().trim();

        if (input.equalsIgnoreCase("all")) return allSources;

        List<ApiSource> selected = new ArrayList<>();
        for (String part : input.split(",")) {
            try {
                int idx = Integer.parseInt(part.trim()) - 1;
                if (idx >= 0 && idx < allSources.size()) selected.add(allSources.get(idx));
            } catch (NumberFormatException ignored) {}
        }
        return selected.isEmpty() ? allSources : selected;
    }

    static void viewFile(Scanner scanner) {
        System.out.print("Имя файла: ");
        String fileName = scanner.nextLine().trim();
        if (fileName.isEmpty()) { System.out.println("Имя не указано"); return; }

        System.out.print("Фильтр по API (название или 'all') [all]: ");
        String filter = scanner.nextLine().trim();
        if (filter.isEmpty() || filter.equalsIgnoreCase("all")) filter = null;

        DataStorage tempStorage = fileName.endsWith(".csv") ? new CsvStorage() : new JsonStorage();
        DataAggregator aggregator = new DataAggregator(List.of(), tempStorage);
        aggregator.displayFileContent(Path.of(fileName), filter);
    }

    static Map<String, String> parseArgs(String[] args) {
        Map<String, String> map = new HashMap<>();
        for (String arg : args) {
            if (arg.startsWith("--")) {
                String[] kv = arg.substring(2).split("=", 2);
                map.put(kv[0], kv.length > 1 ? kv[1] : "true");
            }
        }
        return map;
    }

    static List<ApiSource> filterSources(List<ApiSource> all, List<String> names) {
        if (names.contains("all")) return all;
        return all.stream()
                .filter(s -> names.stream().anyMatch(n -> s.getName().equalsIgnoreCase(n.trim())))
                .toList();
    }

    static long parseLong(String input, long defaultValue) {
        try {
            return Long.parseLong(input);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    static int parseInt(String input, int defaultValue) {
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}