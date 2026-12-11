package com.example.releves.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IndexingPropertiesTest {

    @Test
    void conserveLesValeursQuandLaConfigurationEstValide() {
        IndexingProperties properties =
                new IndexingProperties("data/releves.csv", 500, 20);

        assertThat(properties.csvPath()).isEqualTo("data/releves.csv");
        assertThat(properties.batchSize()).isEqualTo(500);
        assertThat(properties.limit()).isEqualTo(20);
    }

    @Test
    void accepteUneLimiteNulleQuiSignifieTousLesReleves() {
        IndexingProperties properties =
                new IndexingProperties("data/releves.csv", 500, 0);

        assertThat(properties.limit()).isZero();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void refuseUnCheminCsvAbsentOuVide(String csvPath) {
        assertThatThrownBy(() -> new IndexingProperties(csvPath, 500, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("chemin du fichier CSV");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -500})
    void refuseUneTailleDeLotNulleOuNegative(int batchSize) {
        assertThatThrownBy(
                () -> new IndexingProperties("data/releves.csv", batchSize, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("taille des lots");
    }

    @Test
    void refuseUneLimiteNegative() {
        assertThatThrownBy(
                () -> new IndexingProperties("data/releves.csv", 500, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("limite");
    }
}