package com.example.releves.indexation.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IndexingResultTest {

    @Test
    void additionneLesRelevesIndexesEtIgnoresDansLeTotalTraite() {
        IndexingResult result =
                new IndexingResult(900, 100, 3, 1_500, 600.0, 4096);

        assertThat(result.processedCount()).isEqualTo(1_000);
    }
}