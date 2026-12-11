package com.example.releves.rag.filter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ReleveFilterDictionaryTest {

    private final ReleveFilterDictionary dictionary =
            new ReleveFilterDictionary(() -> Set.of("Nîmes", "Saint-Étienne", "Brest"));

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Nîmes                  | nimes",
            "Saint-Étienne          | saint-etienne",
            "Charleville-Mézières   | charleville-mezieres",
            "FÉVRIER                | fevrier",
            "SUSPICION_FRAUDE       | suspicion fraude",
            "  trop    d'espaces  ' | trop d'espaces '"
    })
    void normaliseLeTexteEnMinusculesSansAccentNiSoulignement(
            String brut, String attendu) {
        assertThat(ReleveFilterDictionary.normalize(brut)).isEqualTo(attendu);
    }

    @Test
    void remplaceLApostropheTypographiqueParUneApostropheDroite() {
        assertThat(ReleveFilterDictionary.normalize("pas d\u2019anomalie"))
                .isEqualTo("pas d'anomalie");
    }

    @Test
    void connaitLesDouzeMoisSansAccent() {
        assertThat(dictionary.months()).hasSize(12)
                .containsEntry("janvier", 1)
                .containsEntry("fevrier", 2)
                .containsEntry("aout", 8)
                .containsEntry("decembre", 12);
    }

    @Test
    void connaitLesHuitCodesDAnomalieAvecDesSynonymes() {
        assertThat(dictionary.anomalies()).containsOnlyKeys(
                "SURCONSOMMATION", "DEFAUT_COMMUNICATION", "CONSOMMATION_NULLE",
                "DEFAUT_MATERIEL", "INDEX_INCOHERENT", "COMPTEUR_INACCESSIBLE",
                "SUSPICION_FRAUDE", "AUCUNE");
        assertThat(dictionary.anomalies().get("SUSPICION_FRAUDE"))
                .contains("fraude", "compteur shunte");
    }

    @Test
    void associeChaqueCommuneNormaliseeASonNomOriginal() {
        assertThat(dictionary.communes())
                .containsEntry("nimes", "Nîmes")
                .containsEntry("saint-etienne", "Saint-Étienne")
                .containsEntry("brest", "Brest")
                .hasSize(3);
    }

    @Test
    void renvoieUneTableDeCommunesVideQuandLeCatalogueEstVide() {
        ReleveFilterDictionary vide = new ReleveFilterDictionary(Set::of);

        assertThat(vide.communes()).isEmpty();
    }
}