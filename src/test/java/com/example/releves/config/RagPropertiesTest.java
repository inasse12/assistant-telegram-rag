package com.example.releves.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RagPropertiesTest {

    @Test
    void conserveLesValeursQuandLaConfigurationEstValide() {
        RagProperties properties = new RagProperties(25, 0.5);

        assertThat(properties.topK()).isEqualTo(25);
        assertThat(properties.similarityThreshold()).isEqualTo(0.5);
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, 1.0})
    void accepteLesBornesDuSeuilDeSimilarite(double seuil) {
        assertThat(new RagProperties(5, seuil).similarityThreshold())
                .isEqualTo(seuil);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -25})
    void refuseUnNombreDeDocumentsNulOuNegatif(int topK) {
        assertThatThrownBy(() -> new RagProperties(topK, 0.5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("topK");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.1, 1.1, Double.NaN,
            Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void refuseUnSeuilHorsDeLIntervalleZeroUn(double seuil) {
        assertThatThrownBy(() -> new RagProperties(5, seuil))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("seuil de similarité");
    }
}