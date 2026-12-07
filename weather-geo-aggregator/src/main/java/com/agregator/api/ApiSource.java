package com.agregator.api;

import com.agregator.model.AggregatedRecord;
import java.util.List;
import java.util.Map;

public interface ApiSource {
    String getName();

    List<AggregatedRecord> fetch(Map<String, String> queryParams) throws Exception;
}