package com.example.releves.indexation.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BatchResultTest {

    @Test
    void additionneLesRelevesIndexesEtIgnoresDansLeTotalTraite() {
        assertThat(new BatchResult(400, 100).processedCount()).isEqualTo(500);
    }

    @Test
    void renvoieZeroQuandAucunReleveNEstTraite() {
        assertThat(new BatchResult(0, 0).processedCount()).isZero();
    }
}