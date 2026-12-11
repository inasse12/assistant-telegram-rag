package com.example.releves.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TelegramPropertiesTest {

    @Test
    void conserveLesValeursQuandLaConfigurationEstValide() {
        TelegramProperties properties =
                new TelegramProperties(true, "jeton", Set.of(1L, 2L), 4, 50);

        assertThat(properties.enabled()).isTrue();
        assertThat(properties.token()).isEqualTo("jeton");
        assertThat(properties.allowedChatIds()).containsExactlyInAnyOrder(1L, 2L);
        assertThat(properties.workers()).isEqualTo(4);
        assertThat(properties.queueCapacity()).isEqualTo(50);
    }

    @Test
    void remplaceUneListeBlancheAbsenteParUnEnsembleVide() {
        TelegramProperties properties =
                new TelegramProperties(false, "", null, 4, 50);

        assertThat(properties.allowedChatIds()).isEmpty();
    }

    @Test
    void copieLaListeBlancheDeManiereImmuable() {
        Set<Long> source = new HashSet<>(Set.of(1L));
        TelegramProperties properties =
                new TelegramProperties(false, "", source, 4, 50);

        source.add(2L);

        assertThat(properties.allowedChatIds()).containsExactly(1L);
        assertThatThrownBy(() -> properties.allowedChatIds().add(3L))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void refuseUnNombreDeThreadsNulOuNegatif(int workers) {
        assertThatThrownBy(
                () -> new TelegramProperties(false, "", Set.of(), workers, 50))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("threads");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void refuseUneFileDAttenteNulleOuNegative(int capacite) {
        assertThatThrownBy(
                () -> new TelegramProperties(false, "", Set.of(), 4, capacite))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("file d'attente");
    }
}