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
class WeatherSourceTest {

    @Mock
    private HttpClient mockClient;

    @Mock
    private HttpResponse<String> mockResponse;

    private WeatherSource source;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        source = new WeatherSource(mockClient, mapper);
    }

    @Test
    void fetch_shouldParseJsonOnHttp200() throws Exception {
        String json = "{\"latitude\":55.75,\"current_weather\":{\"temperature\":20}}";

        when(mockResponse.statusCode()).thenReturn(200);
        when(mockResponse.body()).thenReturn(json);

        when(mockClient.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        List<AggregatedRecord> records = source.fetch(Map.of("latitude", "55.75"));

        assertEquals(1, records.size());
        assertEquals("open_meteo_weather", records.get(0).source());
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

    @Test
    void fetch_shouldPropagateNetworkException() throws Exception {
        when(mockClient.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)))
                .thenThrow(new RuntimeException("Timeout"));

        assertThrows(Exception.class, () -> source.fetch(Map.of()));
    }
}