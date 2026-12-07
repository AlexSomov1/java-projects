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
class AirQualitySourceTest {

    @Mock
    private HttpClient mockClient;

    @Mock
    private HttpResponse<String> mockResponse;

    private AirQualitySource source;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        source = new AirQualitySource(mockClient, mapper);
    }

    @Test
    void fetch_shouldParseAirQualityJson() throws Exception {
        String json = "{\"current\": {\"pm2_5\": 15}}";

        when(mockResponse.statusCode()).thenReturn(200);
        when(mockResponse.body()).thenReturn(json);

        when(mockClient.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        List<AggregatedRecord> records = source.fetch(Map.of("latitude", "55.75"));

        assertEquals(1, records.size());
        assertEquals("open_meteo_air_quality", records.get(0).source());
    }

    @Test
    void fetch_shouldReturnEmptyListOnHttpError() throws Exception {
        when(mockResponse.statusCode()).thenReturn(404);
        when(mockResponse.body()).thenReturn("Not Found");

        when(mockClient.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        List<AggregatedRecord> records = source.fetch(Map.of());

        assertTrue(records.isEmpty());
    }

    @Test
    void fetch_shouldReturnEmptyListOnNetworkException() throws Exception {
        when(mockClient.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)))
                .thenThrow(new RuntimeException("Connection refused"));

        List<AggregatedRecord> records = source.fetch(Map.of());

        assertTrue(records.isEmpty());
    }

    @Test
    void fetch_shouldReturnEmptyListOnInvalidJson() throws Exception {
        when(mockResponse.statusCode()).thenReturn(200);
        when(mockResponse.body()).thenReturn("Not a JSON {{{");

        when(mockClient.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        List<AggregatedRecord> records = source.fetch(Map.of());

        assertTrue(records.isEmpty());
    }
}