package com.example.releves.rag.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ReleveStatsTest {

    @Test
    void calculeLaMoyenneParReleve() {
        ReleveStats stats = new ReleveStats(4, 2, 1000);

        assertThat(stats.moyenneKwh()).isCloseTo(250.0, within(0.001));
        assertThat(stats.isEmpty()).isFalse();
    }

    @Test
    void uneStatistiqueSansReleveEstVideEtSaMoyenneVautZero() {
        ReleveStats stats = new ReleveStats(0, 0, 0);

        assertThat(stats.isEmpty()).isTrue();
        assertThat(stats.moyenneKwh()).isZero();
    }
}