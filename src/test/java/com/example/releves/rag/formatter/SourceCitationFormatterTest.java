package com.example.releves.rag.formatter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SourceCitationFormatterTest {

    private static final String PDL = "01016455098396";

    private static final Document DECEMBRE =
            releve("REL-0055158", "23/12/2025", 758);

    private static final Document JANVIER_2025 =
            releve("REL-0011158", "23/01/2025", 719);

    private static final Document OCTOBRE =
            releve("REL-0047158", "23/10/2025", 549);

    private static final Document JANVIER_2026 =
            releve("REL-0059158", "23/01/2026", 711);

    private static final List<Document> DOCUMENTS =
            List.of(DECEMBRE, JANVIER_2025, OCTOBRE, JANVIER_2026);

    @Test
    @DisplayName("Remplace l'identifiant interne par le PDL et la date")
    void shouldReplaceInternalIdWithPdlAndDate() {

        String result = SourceCitationFormatter.normalize(
                "La consommation est de 711 kWh. Sources : REL-0059158",
                DOCUMENTS);

        assertThat(result).isEqualTo(
                "La consommation est de 711 kWh.\n\nSources :\n- PDL "
                        + PDL + ", 23/01/2026");
    }

    @Test
    @DisplayName("Ne garde que le relevé dont la consommation est dans la réponse")
    void shouldKeepOnlyTheCitedRecordMatchingTheValue() {

        String result = SourceCitationFormatter.normalize(
                "Décembre, 758 kWh.\n\nSources :\n- REL-0011158\n"
                        + "- REL-0055158\n- REL-0047158",
                DOCUMENTS);

        assertThat(result).isEqualTo(
                "Décembre, 758 kWh.\n\nSources :\n- PDL "
                        + PDL + ", 23/12/2025");
    }

    @Test
    @DisplayName("Garde la première source si aucune valeur ne correspond")
    void shouldFallBackToFirstCitedRecord() {

        String result = SourceCitationFormatter.normalize(
                "Linky 9 kVA.\n\nSources :\n- REL-0047158\n- REL-0011158",
                DOCUMENTS);

        assertThat(result).isEqualTo(
                "Linky 9 kVA.\n\nSources :\n- PDL " + PDL + ", 23/10/2025");
    }

    @Test
    @DisplayName("Limite le nombre de sources à trois")
    void shouldLimitSourcesToThree() {

        List<Document> documents = new ArrayList<>();
        StringBuilder answer = new StringBuilder("Total de 9 kWh.\n\nSources :");

        for (int i = 1; i <= 5; i++) {
            documents.add(releve("REL-000000" + i, "0" + i + "/01/2025", 9));
            answer.append("\n- REL-000000").append(i);
        }

        String result = SourceCitationFormatter.normalize(
                answer.toString(), documents);

        assertThat(result.lines().filter(l -> l.startsWith("- ")).count())
                .isEqualTo(3);
    }

    @Test
    @DisplayName("Ne cite jamais deux fois le même relevé")
    void shouldNotRepeatTheSameRecord() {

        String result = SourceCitationFormatter.normalize(
                "Ok. Sources : REL-0055158 et REL-0055158",
                DOCUMENTS);

        assertThat(result).isEqualTo(
                "Ok.\n\nSources :\n- PDL " + PDL + ", 23/12/2025");
    }

    @Test
    @DisplayName("Laisse un identifiant inconnu inchangé")
    void shouldKeepUnknownIdentifier() {

        String result = SourceCitationFormatter.normalize(
                "Réponse.\n\nSources :\n- REL-0099999", DOCUMENTS);

        assertThat(result).isEqualTo("Réponse.\n\nSources :\n- REL-0099999");
    }

    @Test
    @DisplayName("Remplace aussi un identifiant cité dans le corps de la réponse")
    void shouldReplaceIdentifierInsideTheBody() {

        String result = SourceCitationFormatter.normalize(
                "Le relevé REL-0059158 indique 711 kWh.", DOCUMENTS);

        assertThat(result).isEqualTo(
                "Le relevé PDL " + PDL + ", 23/01/2026 indique 711 kWh.");
    }

    @Test
    @DisplayName("Retire le mot « relevé » d'une source déjà au format PDL")
    void shouldCleanSourcesAlreadyInPdlFormat() {

        String result = SourceCitationFormatter.normalize(
                "Ok.\n\nSources :\n- PDL " + PDL + ", relevé du 23/12/2025.",
                DOCUMENTS);

        assertThat(result).isEqualTo(
                "Ok.\n\nSources :\n- PDL " + PDL + ", 23/12/2025.");
    }

    @Test
    @DisplayName("Ne modifie pas une réponse sans identifiant ni source")
    void shouldLeaveRefusalUntouched() {

        assertThat(SourceCitationFormatter.normalize("Refus.", DOCUMENTS))
                .isEqualTo("Refus.");
    }

    @Test
    @DisplayName("Gère une réponse nulle ou une liste de documents vide")
    void shouldHandleNullAndEmptyInputs() {

        assertThat(SourceCitationFormatter.normalize(null, DOCUMENTS))
                .isNull();
        assertThat(SourceCitationFormatter.normalize("REL-0059158", List.of()))
                .isEqualTo("REL-0059158");
        assertThat(SourceCitationFormatter.normalize("REL-0059158", null))
                .isEqualTo("REL-0059158");
    }

    private static Document releve(String id, String date, int consommation) {

        String text = "Le relevé numéro " + id
                + " concerne le point de livraison " + PDL
                + ". Il a été effectué le " + date
                + ". La consommation enregistrée depuis le relevé précédent est de "
                + consommation + " kWh.";

        return new Document(id, text, Map.of("id_releve", id, "pdl", PDL));
    }
}