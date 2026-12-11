package com.example.releves.indexation.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class IndexingProgressTest {

    @Test
    void numeroteLesLotsALaSuiteLesUnsDesAutres() {
        IndexingProgress progress = new IndexingProgress(1_000);

        assertThat(progress.nextBatchNumber()).isEqualTo(1);

        progress.recordBatch(new BatchResult(500, 0));

        assertThat(progress.nextBatchNumber()).isEqualTo(2);
    }

    @Test
    void cumuleLesRelevesIndexesEtIgnoresDeTousLesLots() {
        IndexingProgress progress = new IndexingProgress(1_000);

        progress.recordBatch(new BatchResult(300, 200));
        progress.recordBatch(new BatchResult(100, 0));

        assertThat(progress.getProcessedCount()).isEqualTo(600);
    }

    @Test
    void calculeLePourcentageDAvancement() {
        IndexingProgress progress = new IndexingProgress(1_000);

        progress.recordBatch(new BatchResult(250, 250));

        assertThat(progress.getPercentage()).isEqualTo(50.0);
    }

    @Test
    void plafonneLePourcentageACentQuandLeTotalAttenduEstDepasse() {
        IndexingProgress progress = new IndexingProgress(100);

        progress.recordBatch(new BatchResult(150, 0));

        assertThat(progress.getPercentage()).isEqualTo(100.0);
    }

    @Test
    void indiqueCentPourCentQuandAucunReleveNEstAttendu() {
        assertThat(new IndexingProgress(0).getPercentage()).isEqualTo(100.0);
    }

    @Test
    void donneUnTempsRestantNulQuandToutEstTraite() {
        IndexingProgress progress = new IndexingProgress(100);

        progress.recordBatch(new BatchResult(100, 0));

        assertThat(progress.getEstimatedRemainingTime()).isEqualTo(Duration.ZERO);
    }

    @Test
    void donneUnTempsRestantNulAvantLePremierLot() {
        assertThat(new IndexingProgress(1_000).getEstimatedRemainingTime())
                .isEqualTo(Duration.ZERO);
    }

    @Test
    void estimeUnTempsRestantPositifQuandUneMoitieSeulementEstTraitee() {
        IndexingProgress progress = new IndexingProgress(1_000);

        progress.recordBatch(new BatchResult(500, 0));

        assertThat(progress.getEstimatedRemainingTime())
                .isGreaterThanOrEqualTo(Duration.ofSeconds(1));
    }

    @Test
    void calculeUnDebitDIndexationPositifQuandDesRelevesSontIndexes() {
        IndexingProgress progress = new IndexingProgress(1_000);

        progress.recordBatch(new BatchResult(500, 0));

        assertThat(progress.getIndexingRate()).isPositive();
        assertThat(progress.getProcessingRate()).isPositive();
    }

    @Test
    void neComptePasLesRelevesIgnoresDansLeDebitDIndexation() {
        IndexingProgress progress = new IndexingProgress(1_000);

        progress.recordBatch(new BatchResult(0, 500));

        assertThat(progress.getIndexingRate()).isZero();
        assertThat(progress.getProcessingRate()).isPositive();
    }

    @Test
    void construitLeResultatFinalAvecLesCompteursEtLaTailleDeLaTable() {
        IndexingProgress progress = new IndexingProgress(1_000);
        progress.recordBatch(new BatchResult(800, 150));

        IndexingResult result = progress.toResult(5, 8_192);

        assertThat(result.indexedCount()).isEqualTo(800);
        assertThat(result.skippedCount()).isEqualTo(150);
        assertThat(result.rejectedCount()).isEqualTo(5);
        assertThat(result.tableSizeBytes()).isEqualTo(8_192);
        assertThat(result.durationMillis()).isNotNegative();
        assertThat(result.documentsPerSecond()).isPositive();
        assertThat(result.processedCount()).isEqualTo(950);
    }

    @Test
    void mesureUneDureeEcouleePositiveOuNulle() {
        assertThat(new IndexingProgress(10).getElapsedTime())
                .isGreaterThanOrEqualTo(Duration.ZERO);
    }

    @Test
    void journaliseUneInterruptionSansLeverDException() {
        IndexingProgress progress = new IndexingProgress(1_000);

        assertThatCode(() -> progress.logFailure(new IllegalStateException("panne")))
                .doesNotThrowAnyException();
    }
}