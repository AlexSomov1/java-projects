package com.agregator.api;

import com.agregator.model.AggregatedRecord;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EarthquakeSourceTest {

    @Mock
    private HttpClient mockClient;

    @Mock
    private HttpResponse<String> mockResponse;

    private EarthquakeSource source;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        source = new EarthquakeSource(mockClient, mapper);
    }

    @Test
    void fetch_shouldParseFeaturesArray() throws Exception {
        String json = "{\"features\": [{\"id\": \"eq1\"}, {\"id\": \"eq2\"}]}";

        when(mockResponse.statusCode()).thenReturn(200);
        when(mockResponse.body()).thenReturn(json);

        when(mockClient.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        List<AggregatedRecord> records = source.fetch(Map.of());

        assertEquals(2, records.size());
        assertEquals("usgs_earthquakes", records.get(0).source());
    }

    @Test
    void fetch_shouldReturnRootIfNoFeatures() throws Exception {
        String json = "{\"metadata\": {\"count\": 0}, \"features\": []}";

        when(mockResponse.statusCode()).thenReturn(200);
        when(mockResponse.body()).thenReturn(json);

        when(mockClient.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        List<AggregatedRecord> records = source.fetch(Map.of());

        assertEquals(1, records.size());
    }

    @Test
    void fetch_shouldThrowExceptionOnHttpError() throws Exception {
        when(mockResponse.statusCode()).thenReturn(500);

        when(mockClient.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        assertThrows(RuntimeException.class, () -> source.fetch(Map.of()));
    }
}