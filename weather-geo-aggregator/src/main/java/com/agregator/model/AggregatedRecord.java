package com.agregator.model;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

public record AggregatedRecord(
        String id,
        String source,
        Instant timestamp,
        JsonNode data
) {
    public AggregatedRecord(String source, JsonNode data) {
        this(UUID.randomUUID().toString(), source, Instant.now(), data);
    }
}