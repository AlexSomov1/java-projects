package com.agregator.api;

import com.agregator.model.AggregatedRecord;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

public class WeatherSource implements ApiSource {

    private static final String BASE_URL = "https://api.open-meteo.com/v1/forecast";
    private final HttpClient client;
    private final ObjectMapper mapper;

    public WeatherSource() {
        this.client = HttpClient.newHttpClient();
        this.mapper = new ObjectMapper();
    }

    public WeatherSource(HttpClient client, ObjectMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    @Override
    public String getName() {
        return "open_meteo_weather";
    }

    @Override
    public List<AggregatedRecord> fetch(Map<String, String> queryParams) throws Exception {
        String url = buildUrl(queryParams);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException("Weather API error: " + response.statusCode());
        }

        JsonNode jsonData = mapper.readTree(response.body());

        return List.of(new AggregatedRecord(getName(), jsonData));
    }

    private String buildUrl(Map<String, String> params) {
        StringBuilder url = new StringBuilder(BASE_URL);
        url.append("?");

        if (params == null || params.isEmpty()) {
            url.append("latitude=55.75");
            url.append("&longitude=37.62");
            url.append("&current_weather=true");
            url.append("&hourly=temperature_2m,precipitation");
        } else {
            boolean first = true;
            for (Map.Entry<String, String> entry : params.entrySet()) {
                if (!first) {
                    url.append("&");
                }
                url.append(entry.getKey()).append("=").append(entry.getValue());
                first = false;
            }
        }

        return url.toString();
    }
}