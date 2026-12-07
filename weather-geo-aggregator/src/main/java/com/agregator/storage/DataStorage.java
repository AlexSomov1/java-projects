package com.agregator.storage;

import com.agregator.model.AggregatedRecord;
import java.nio.file.Path;
import java.util.List;

public interface DataStorage {
    void save(List<AggregatedRecord> records, Path filePath, boolean append) throws Exception;

    List<AggregatedRecord> load(Path filePath) throws Exception;
}