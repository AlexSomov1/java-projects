package com.agregator.aggregator;

import com.agregator.api.ApiSource;
import com.agregator.model.AggregatedRecord;
import com.agregator.storage.DataStorage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DataAggregatorTest {

    @Mock
    private ApiSource source1;
    @Mock
    private ApiSource source2;
    @Mock
    private DataStorage storage;

    @InjectMocks
    private DataAggregator aggregator;

    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        aggregator = new DataAggregator(List.of(source1, source2), storage);
    }

    @Test
    void aggregateAndSave_shouldFetchFromAllSourcesAndSave() throws Exception {
        AggregatedRecord rec = new AggregatedRecord("api1", mapper.createObjectNode().put("temp", 20));
        when(source1.fetch(any())).thenReturn(List.of(rec));
        when(source2.fetch(any())).thenReturn(List.of());

        aggregator.aggregateAndSave(List.of(source1, source2), Map.of(), Path.of("test.json"), false);

        verify(source1).fetch(any());
        verify(source2).fetch(any());
        verify(storage).save(anyList(), eq(Path.of("test.json")), eq(false));
    }

    @Test
    void aggregateAndSave_shouldHandleSourceExceptionGracefully() throws Exception {
        when(source1.fetch(any())).thenThrow(new RuntimeException("Network error"));
        when(source2.fetch(any())).thenReturn(List.of(new AggregatedRecord("api2", mapper.createObjectNode())));

        assertDoesNotThrow(() -> aggregator.aggregateAndSave(List.of(source1, source2), Map.of(), Path.of("test.json"), false));
        verify(storage).save(anyList(), any(), anyBoolean());
    }

    @Test
    void displayFileContent_shouldFilterBySource() throws Exception {
        List<AggregatedRecord> mockData = List.of(
                new AggregatedRecord("weather", mapper.createObjectNode()),
                new AggregatedRecord("quake", mapper.createObjectNode())
        );
        when(storage.load(any())).thenReturn(mockData);

        assertDoesNotThrow(() -> aggregator.displayFileContent(Path.of("test.json"), "weather"));
        verify(storage).load(any());
    }

    @Test
    void aggregateAndSave_shouldHandleEmptyResults() throws Exception {
        when(source1.fetch(any())).thenReturn(List.of());
        when(source2.fetch(any())).thenReturn(List.of());

        aggregator.aggregateAndSave(List.of(source1, source2), Map.of(), Path.of("test.json"), false);

        verify(storage, never()).save(anyList(), any(), anyBoolean());
    }

    @Test
    void aggregateAndSave_shouldWorkWithMultipleSources() throws Exception {
        AggregatedRecord rec1 = new AggregatedRecord("api1", mapper.createObjectNode().put("v", 1));
        AggregatedRecord rec2 = new AggregatedRecord("api2", mapper.createObjectNode().put("v", 2));

        when(source1.fetch(any())).thenReturn(List.of(rec1));
        when(source2.fetch(any())).thenReturn(List.of(rec2));

        aggregator.aggregateAndSave(List.of(source1, source2), Map.of(), Path.of("test.json"), false);

        verify(storage).save(anyList(), eq(Path.of("test.json")), eq(false));
    }


}