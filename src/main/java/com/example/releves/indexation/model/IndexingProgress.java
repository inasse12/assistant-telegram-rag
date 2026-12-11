package com.example.releves.indexation.model;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Locale;

public class IndexingProgress {

    private static final Logger log =
            LoggerFactory.getLogger(IndexingProgress.class);
    private final long startNanos = System.nanoTime();
    private final long expectedTotal;

    private long indexedCount;
    private long skippedCount;
    private long batchNumber;

    public IndexingProgress(long expectedTotal) {
        this.expectedTotal = expectedTotal;
    }

    public void recordBatch(BatchResult result) {

        indexedCount += result.indexedCount();
        skippedCount += result.skippedCount();
        batchNumber++;

        logProgress();
    }

    public long nextBatchNumber() {
        return batchNumber + 1;
    }

    public long getProcessedCount() {
        return indexedCount + skippedCount;
    }

    public Duration getElapsedTime() {
        return Duration.ofNanos(
                System.nanoTime() - startNanos
        );
    }

    public double getIndexingRate() {
        return indexedCount / elapsedSeconds();
    }

    public double getProcessingRate() {
        return getProcessedCount() / elapsedSeconds();
    }

    public double getPercentage() {

        if (expectedTotal == 0) {
            return 100.0;
        }

        return Math.min(
                getProcessedCount() * 100.0 / expectedTotal,
                100.0
        );
    }

    public Duration getEstimatedRemainingTime() {

        long remaining = Math.max(
                expectedTotal - getProcessedCount(),
                0
        );

        double rate = getProcessingRate();

        long seconds = rate > 0
                ? (long) Math.ceil(remaining / rate)
                : 0;

        return Duration.ofSeconds(seconds);
    }

    public IndexingResult toResult(
            long rejectedCount,
            long tableSizeBytes
    ) {

        Duration duration = getElapsedTime();

        double seconds = Math.max(
                duration.toNanos() / 1_000_000_000.0,
                0.001
        );

        return new IndexingResult(
                indexedCount,
                skippedCount,
                rejectedCount,
                duration.toMillis(),
                indexedCount / seconds,
                tableSizeBytes
        );
    }

    public void logFailure(Throwable exception) {

        log.error(
                "Indexation interrompue | "
                        + "Lots terminés : {} | "
                        + "Indexés : {} | Ignorés : {}",
                batchNumber,
                indexedCount,
                skippedCount,
                exception
        );
    }

    private double elapsedSeconds() {

        return Math.max(
                getElapsedTime().toNanos()
                        / 1_000_000_000.0,
                0.001
        );
    }

    private void logProgress() {

        log.info(
                "Lot {} terminé | "
                        + "Traités : {}/{} ({} %) | "
                        + "Indexés : {} | Ignorés : {} | "
                        + "Débit : {} documents/s | "
                        + "Durée : {} | Temps restant estimé : {}",
                batchNumber,
                getProcessedCount(),
                expectedTotal,
                format(getPercentage()),
                indexedCount,
                skippedCount,
                format(getIndexingRate()),
                getElapsedTime(),
                getEstimatedRemainingTime()
        );
    }

    private String format(double value) {
        return String.format(Locale.FRANCE, "%.2f", value);
    }
}