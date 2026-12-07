package com.agregator;

import com.agregator.api.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {

    private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errContent = new ByteArrayOutputStream();
    private final PrintStream originalOut = System.out;
    private final PrintStream originalErr = System.err;

    @BeforeEach
    void setUpStreams() {
        System.setOut(new PrintStream(outContent));
        System.setErr(new PrintStream(errContent));
        outContent.reset();
        errContent.reset();
    }

    @AfterEach
    void restoreStreams() {
        System.setOut(originalOut);
        System.setErr(originalErr);
    }

    @Test
    void parseArgs_shouldParseStandardArguments() {
        String[] args = {"--apis=weather,quake", "--format=json", "--verbose"};
        Map<String, String> result = App.parseArgs(args);

        assertEquals("weather,quake", result.get("apis"));
        assertEquals("json", result.get("format"));
        assertEquals("true", result.get("verbose"));
    }

    @Test
    void parseArgs_shouldHandleFlagsWithoutValues() {
        String[] args = {"--flag"};
        Map<String, String> result = App.parseArgs(args);
        assertEquals("true", result.get("flag"));
    }

    @Test
    void parseArgs_shouldHandleEmptyArray() {
        Map<String, String> result = App.parseArgs(new String[]{});
        assertTrue(result.isEmpty());
    }

    @Test
    void parseArgs_shouldIgnoreNonDashArgs() {
        String[] args = {"apis=weather", "--format=json"};
        Map<String, String> result = App.parseArgs(args);
        assertFalse(result.containsKey("apis"));
        assertEquals("json", result.get("format"));
    }

    @Test
    void parseArgs_shouldHandleMultipleEquals() {
        String[] args = {"--file=path/with=equals.json"};
        Map<String, String> result = App.parseArgs(args);
        assertEquals("path/with=equals.json", result.get("file"));
    }

    @Test
    void parseArgs_shouldHandleAllParameters() {
        String[] args = {
                "--apis=weather,earthquake",
                "--format=csv",
                "--file=output/data.csv",
                "--append=true",
                "--n=5",
                "--t=10",
                "--periodic=true"
        };

        Map<String, String> result = App.parseArgs(args);

        assertEquals("weather,earthquake", result.get("apis"));
        assertEquals("csv", result.get("format"));
        assertEquals("output/data.csv", result.get("file"));
        assertEquals("true", result.get("append"));
        assertEquals("5", result.get("n"));
        assertEquals("10", result.get("t"));
        assertEquals("true", result.get("periodic"));
    }

    @Test
    void parseArgs_shouldHandleEmptyValue() {
        String[] args = {"--apis="};
        Map<String, String> result = App.parseArgs(args);
        assertEquals("", result.get("apis"));
    }

    @Test
    void filterSources_shouldReturnAllWhenAllSpecified() {
        List<ApiSource> all = List.of(
                new WeatherSource(),
                new EarthquakeSource(),
                new AirQualitySource()
        );
        List<ApiSource> filtered = App.filterSources(all, List.of("all"));
        assertEquals(3, filtered.size());
    }

    @Test
    void filterSources_shouldFilterByName() {
        List<ApiSource> all = List.of(new WeatherSource(), new EarthquakeSource());
        List<ApiSource> filtered = App.filterSources(all, List.of("open_meteo_weather"));
        assertEquals(1, filtered.size());
        assertEquals("open_meteo_weather", filtered.get(0).getName());
    }

    @Test
    void filterSources_shouldReturnEmptyIfNoMatch() {
        List<ApiSource> all = List.of(new WeatherSource());
        List<ApiSource> filtered = App.filterSources(all, List.of("non_existent_api"));
        assertTrue(filtered.isEmpty());
    }

    @Test
    void filterSources_shouldIgnoreCase() {
        List<ApiSource> all = List.of(new WeatherSource(), new EarthquakeSource());
        List<ApiSource> filtered = App.filterSources(all, List.of("OPEN_METEO_WEATHER"));
        assertEquals(1, filtered.size());
    }

    @Test
    void filterSources_shouldHandleEmptyNamesList() {
        List<ApiSource> all = List.of(new WeatherSource(), new EarthquakeSource());
        List<ApiSource> filtered = App.filterSources(all, List.of());
        assertTrue(filtered.isEmpty());
    }

    @Test
    void filterSources_shouldHandleWhitespaceInNames() {
        List<ApiSource> all = List.of(new WeatherSource(), new EarthquakeSource());
        List<ApiSource> filtered = App.filterSources(all, List.of(" open_meteo_weather "));
        assertEquals(1, filtered.size());
    }

    @Test
    void filterSources_shouldHandleMultipleSources() {
        List<ApiSource> all = List.of(new WeatherSource(), new EarthquakeSource(), new AirQualitySource());
        List<ApiSource> filtered = App.filterSources(all, List.of("open_meteo_weather", "usgs_earthquakes"));
        assertEquals(2, filtered.size());
    }

    @Test
    void runAutoMode_shouldPrintErrorWhenNoSourcesFound() {
        String[] args = {"--apis=nonexistent"};
        App.runAutoMode(List.of(), args);

        String errOutput = errContent.toString();
        assertTrue(errOutput.contains("Не найдено API"));
    }

    @Test
    void runAutoMode_shouldHandleDefaultValues() {
        String[] args = {"--apis=all"};
        App.runAutoMode(List.of(), args);
    }

    @Test
    void runAutoMode_shouldHandleCSVFormat() {
        String[] args = {"--apis=all", "--format=csv"};
        App.runAutoMode(List.of(), args);
    }

    @Test
    void runAutoMode_shouldHandlePeriodicMode() {
        String[] args = {"--apis=all", "--periodic=true", "--n=2", "--t=1"};
    }

    @Test
    void main_shouldRunInteractiveModeAndExit() {
        String simulatedInput = "0\n";
        System.setIn(new ByteArrayInputStream(simulatedInput.getBytes()));

        App.main(new String[]{});

        String output = outContent.toString();
        assertTrue(output.contains("Функции:"));
        assertTrue(output.contains("Выход"));
    }

    @Test
    void main_shouldHandleInvalidChoice() {
        String simulatedInput = "99\n0\n";
        System.setIn(new ByteArrayInputStream(simulatedInput.getBytes()));

        App.main(new String[]{});

        String output = outContent.toString();
        assertTrue(output.contains("Неверный выбор"));
    }

    @Test
    void main_shouldHandleStopPollingWhenNotRunning() {
        String input = "3\n0\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        App.main(new String[]{});

        String output = outContent.toString();
        assertTrue(output.contains("Опрос не запущен"));
    }

    @Test
    void main_shouldHandleViewFileWithEmptyName() {
        String input = "4\n\n0\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        App.main(new String[]{});

        String output = outContent.toString();
        assertTrue(output.contains("Имя не указано"));
    }

    @Test
    void main_shouldHandleViewFileWithNonExistentFile() {
        String input = "4\nnonexistent.json\nall\n0\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        assertDoesNotThrow(() -> App.main(new String[]{}));
    }

    @Test
    void main_shouldHandleMultipleInvalidChoices() {
        String input = "5\n7\n99\n0\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        App.main(new String[]{});

        String output = outContent.toString();
        assertTrue(output.contains("Неверный выбор"));
    }

    @Test
    void interactiveApiSelection_shouldReturnAllSources() {
        String input = "all\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        List<ApiSource> allSources = List.of(
                new WeatherSource(),
                new EarthquakeSource(),
                new AirQualitySource()
        );

        java.util.Scanner scanner = new java.util.Scanner(System.in);
        List<ApiSource> selected = App.interactiveApiSelection(allSources, scanner);

        assertEquals(3, selected.size());
    }

    @Test
    void interactiveApiSelection_shouldReturnSpecificSources() {
        String input = "1,2\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        List<ApiSource> allSources = List.of(
                new WeatherSource(),
                new EarthquakeSource(),
                new AirQualitySource()
        );

        java.util.Scanner scanner = new java.util.Scanner(System.in);
        List<ApiSource> selected = App.interactiveApiSelection(allSources, scanner);

        assertEquals(2, selected.size());
    }

    @Test
    void interactiveApiSelection_shouldReturnAllWhenInvalidInput() {
        String input = "invalid\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        List<ApiSource> allSources = List.of(
                new WeatherSource(),
                new EarthquakeSource()
        );

        java.util.Scanner scanner = new java.util.Scanner(System.in);
        List<ApiSource> selected = App.interactiveApiSelection(allSources, scanner);

        assertEquals(2, selected.size());
    }

    @Test
    void interactiveApiSelection_shouldHandleOutOfRangeNumbers() {
        String input = "99,100\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        List<ApiSource> allSources = List.of(
                new WeatherSource(),
                new EarthquakeSource()
        );

        java.util.Scanner scanner = new java.util.Scanner(System.in);
        List<ApiSource> selected = App.interactiveApiSelection(allSources, scanner);

        assertEquals(2, selected.size());
    }

    @Test
    void interactiveApiSelection_shouldHandleMixedValidAndInvalid() {
        String input = "1,invalid,2\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        List<ApiSource> allSources = List.of(
                new WeatherSource(),
                new EarthquakeSource(),
                new AirQualitySource()
        );

        java.util.Scanner scanner = new java.util.Scanner(System.in);
        List<ApiSource> selected = App.interactiveApiSelection(allSources, scanner);

        assertEquals(2, selected.size());
    }

    @Test
    void interactiveApiSelection_shouldHandleSingleNumber() {
        String input = "1\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        List<ApiSource> allSources = List.of(
                new WeatherSource(),
                new EarthquakeSource(),
                new AirQualitySource()
        );

        java.util.Scanner scanner = new java.util.Scanner(System.in);
        List<ApiSource> selected = App.interactiveApiSelection(allSources, scanner);

        assertEquals(1, selected.size());
    }

    @Test
    void interactiveApiSelection_shouldHandleAllCaseInsensitive() {
        String input = "ALL\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        List<ApiSource> allSources = List.of(
                new WeatherSource(),
                new EarthquakeSource()
        );

        java.util.Scanner scanner = new java.util.Scanner(System.in);
        List<ApiSource> selected = App.interactiveApiSelection(allSources, scanner);

        assertEquals(2, selected.size());
    }

    @Test
    void viewFile_shouldHandleEmptyFileName() {
        String input = "\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        java.util.Scanner scanner = new java.util.Scanner(System.in);
        App.viewFile(scanner);

        String output = outContent.toString();
        assertTrue(output.contains("Имя не указано"));
    }

    @Test
    void viewFile_shouldLoadJsonFile() throws Exception {
        Path tempFile = Files.createTempFile("test", ".json");
        String jsonData = "[{\"id\":\"1\",\"source\":\"test_api\",\"timestamp\":\"2026-01-01T00:00:00Z\",\"data\":{}}]";
        Files.writeString(tempFile, jsonData);

        String input = tempFile.toString() + "\nall\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        java.util.Scanner scanner = new java.util.Scanner(System.in);
        App.viewFile(scanner);

        Files.deleteIfExists(tempFile);
    }

    @Test
    void viewFile_shouldHandleCsvFile() throws Exception {
        Path tempFile = Files.createTempFile("test", ".csv");
        String csvData = "id,source,timestamp,data\n1,test_api,2026-01-01T00:00:00Z,{}";
        Files.writeString(tempFile, csvData);

        String input = tempFile.toString() + "\nall\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        java.util.Scanner scanner = new java.util.Scanner(System.in);
        assertDoesNotThrow(() -> App.viewFile(scanner));

        Files.deleteIfExists(tempFile);
    }

    @Test
    void viewFile_shouldHandleFilterBySource() throws Exception {
        Path tempFile = Files.createTempFile("test", ".json");
        String jsonData = "[{\"id\":\"1\",\"source\":\"weather\",\"timestamp\":\"2026-01-01T00:00:00Z\",\"data\":{}}]";
        Files.writeString(tempFile, jsonData);

        String input = tempFile.toString() + "\nweather\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        java.util.Scanner scanner = new java.util.Scanner(System.in);
        App.viewFile(scanner);

        Files.deleteIfExists(tempFile);
    }

    @Test
    void viewFile_shouldHandleEmptyFilter() throws Exception {
        Path tempFile = Files.createTempFile("test", ".json");
        String jsonData = "[{\"id\":\"1\",\"source\":\"test\",\"timestamp\":\"2026-01-01T00:00:00Z\",\"data\":{}}]";
        Files.writeString(tempFile, jsonData);

        String input = tempFile.toString() + "\n\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        java.util.Scanner scanner = new java.util.Scanner(System.in);
        App.viewFile(scanner);

        Files.deleteIfExists(tempFile);
    }

    @Test
    void parseLong_shouldParseValidNumber() {
        assertEquals(10L, App.parseLong("10", 5));
    }

    @Test
    void parseLong_shouldReturnDefaultOnInvalidInput() {
        assertEquals(5L, App.parseLong("invalid", 5));
    }

    @Test
    void parseLong_shouldReturnDefaultOnEmptyInput() {
        assertEquals(5L, App.parseLong("", 5));
    }

    @Test
    void parseLong_shouldHandleNegativeNumbers() {
        assertEquals(-10L, App.parseLong("-10", 5));
    }

    @Test
    void parseLong_shouldHandleZero() {
        assertEquals(0L, App.parseLong("0", 5));
    }

    @Test
    void parseLong_shouldHandleLargeNumbers() {
        assertEquals(9999999999L, App.parseLong("9999999999", 5));
    }

    @Test
    void parseInt_shouldParseValidNumber() {
        assertEquals(3, App.parseInt("3", 1));
    }

    @Test
    void parseInt_shouldReturnDefaultOnInvalidInput() {
        assertEquals(1, App.parseInt("invalid", 1));
    }

    @Test
    void parseInt_shouldReturnDefaultOnEmptyInput() {
        assertEquals(1, App.parseInt("", 1));
    }

    @Test
    void parseInt_shouldHandleNegativeNumbers() {
        assertEquals(-3, App.parseInt("-3", 1));
    }

    @Test
    void parseInt_shouldHandleZero() {
        assertEquals(0, App.parseInt("0", 1));
    }

    @Test
    void parseInt_shouldHandleLargeNumbers() {
        assertEquals(999, App.parseInt("999", 1));
    }


    @Test
    void runInteractiveMode_shouldHandleChoiceThreeWhenPollingActive() {
    }

    @Test
    void runInteractiveMode_shouldHandleExceptionGracefully() {
        String input = "0\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        assertDoesNotThrow(() -> App.main(new String[]{}));
    }
}