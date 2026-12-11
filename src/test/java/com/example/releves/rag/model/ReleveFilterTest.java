package com.example.releves.rag.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ReleveFilterTest {

    static Stream<ReleveFilter> filtresAvecUnCritere() {
        return Stream.of(
                new ReleveFilter("REL-0000001", null, null, null, null, null),
                new ReleveFilter(null, "01016455098396", null, null, null, null),
                new ReleveFilter(null, null, 2026, null, null, null),
                new ReleveFilter(null, null, null, 1, null, null),
                new ReleveFilter(null, null, null, null, "Marseille", null),
                new ReleveFilter(null, null, null, null, null, "SUSPICION_FRAUDE")
        );
    }

    @Test
    void estVideQuandAucunCritereNEstRenseigne() {
        ReleveFilter filtre = new ReleveFilter(null, null, null, null, null, null);

        assertThat(filtre.isEmpty()).isTrue();
    }

    @ParameterizedTest
    @MethodSource("filtresAvecUnCritere")
    void n_estPasVideDesQuUnCritereEstRenseigne(ReleveFilter filtre) {
        assertThat(filtre.isEmpty()).isFalse();
    }

    @Test
    void conserveLesCriteres() {
        ReleveFilter filtre = new ReleveFilter(
                "REL-0000001", "01016455098396", 2026, 1, "Marseille", "AUCUNE");

        assertThat(filtre.idReleve()).isEqualTo("REL-0000001");
        assertThat(filtre.pdl()).isEqualTo("01016455098396");
        assertThat(filtre.annee()).isEqualTo(2026);
        assertThat(filtre.mois()).isEqualTo(1);
        assertThat(filtre.commune()).isEqualTo("Marseille");
        assertThat(filtre.anomalie()).isEqualTo("AUCUNE");
    }
}