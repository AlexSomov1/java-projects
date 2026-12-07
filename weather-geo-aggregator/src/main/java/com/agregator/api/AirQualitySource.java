package com.agregator.api;

import com.agregator.model.AggregatedRecord;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class AirQualitySource implements ApiSource {

    private static final String BASE_URL = "https://air-quality-api.open-meteo.com/v1/air-quality";
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public AirQualitySource() {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = new ObjectMapper();
    }

    public AirQualitySource(HttpClient client, ObjectMapper mapper) {
        this.httpClient = client;
        this.objectMapper = mapper;
    }

    @Override
    public String getName() {
        return "open_meteo_air_quality";
    }

    @Override
    public List<AggregatedRecord> fetch(Map<String, String> queryParams) {
        String url = buildUrl(queryParams);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            System.err.println("Сетевая ошибка при запросе к " + getName() + ": " + e.getMessage());
            return List.of();
        }

        if (response.statusCode() != 200) {
            String bodyPreview = response.body().length() > 150
                    ? response.body().substring(0, 150) + "..."
                    : response.body();
            System.err.println("API " + getName() + " вернул HTTP " + response.statusCode());
            System.err.println("Ответ: " + bodyPreview);
            return List.of();
        }

        try {
            JsonNode dataNode = objectMapper.readTree(response.body());
            return List.of(new AggregatedRecord(getName(), dataNode));
        } catch (Exception e) {
            System.err.println("Ошибка парсинга ответа от " + getName() + ": " + e.getMessage());
            return List.of();
        }
    }

    private String buildUrl(Map<String, String> params) {
        StringBuilder url = new StringBuilder(BASE_URL);
        url.append("?");

        if (params == null || params.isEmpty()) {
            url.append("latitude=55.75");
            url.append("&longitude=37.62");
            url.append("&current=pm2_5,pm10,ozone,nitrogen_dioxide");
        } else {
            boolean first = true;
            for (Map.Entry<String, String> entry : params.entrySet()) {
                if (!first) url.append("&");
                url.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8));
                url.append("=");
                url.append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
                first = false;
            }
        }

        return url.toString();
    }
}