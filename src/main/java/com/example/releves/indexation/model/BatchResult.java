package com.example.releves.indexation.model;

public record BatchResult(
        long indexedCount,
        long skippedCount
) {
    public long processedCount() {
        return indexedCount + skippedCount;
    }
}