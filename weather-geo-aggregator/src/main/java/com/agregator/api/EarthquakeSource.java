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
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class EarthquakeSource implements ApiSource {

    private static final String BASE_URL = "https://earthquake.usgs.gov/fdsnws/event/1/query";
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public EarthquakeSource() {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = new ObjectMapper();
    }

    public EarthquakeSource(HttpClient client, ObjectMapper mapper) {
        this.httpClient = client;
        this.objectMapper = mapper;
    }

    @Override
    public String getName() {
        return "usgs_earthquakes";
    }

    @Override
    public List<AggregatedRecord> fetch(Map<String, String> queryParams) throws Exception {
        String url = buildUrl(queryParams);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Accept", "application/geo+json")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException("Ошибка API " + getName() + ": HTTP " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode features = root.path("features");

        List<AggregatedRecord> records = new ArrayList<>();

        if (features.isArray()) {
            for (JsonNode feature : features) {
                records.add(new AggregatedRecord(getName(), feature));
            }
        }

        if (records.isEmpty()) {
            records.add(new AggregatedRecord(getName(), root));
        }

        return records;
    }

    private String buildUrl(Map<String, String> params) {
        StringBuilder url = new StringBuilder(BASE_URL);
        url.append("?format=geojson");

        if (params == null || params.isEmpty()) {
            String startTime = DateTimeFormatter.ISO_INSTANT
                    .format(Instant.now().minusSeconds(7 * 24 * 3600).atZone(ZoneOffset.UTC));
            url.append("&starttime=").append(startTime);
            url.append("&minmagnitude=3");
            url.append("&limit=10");
        } else {
            for (Map.Entry<String, String> entry : params.entrySet()) {
                url.append("&")
                        .append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8))
                        .append("=")
                        .append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
            }
        }

        return url.toString();
    }
}