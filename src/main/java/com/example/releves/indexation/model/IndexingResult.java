package com.example.releves.indexation.model;

public record IndexingResult(
        long indexedCount,
        long skippedCount,
        long rejectedCount,
        long durationMillis,
        double documentsPerSecond,
        long tableSizeBytes
) {
    public long processedCount() {
        return indexedCount + skippedCount;
    }
}