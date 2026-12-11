package com.example.releves.rag.filter;

import com.example.releves.rag.model.ReleveFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReleveFilterExtractorTest {

    private final ReleveFilterExtractor extractor = new ReleveFilterExtractor(
            new ReleveFilterDictionary(() -> Set.of(
                    "Marseille", "Nîmes", "Saint-Étienne", "Lyon", "Brest")));

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void refuseUneQuestionAbsenteOuVide(String question) {
        assertThatThrownBy(() -> extractor.extract(question))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("question");
    }

    @Test
    void detecteLePdlLeMoisEtLAnneeDeLaQuestion1DeLaRecette() {
        ReleveFilter filtre = extractor.extract(
                "Quelle est la consommation du PDL 01016455098396 en janvier 2026 ?");

        assertThat(filtre.pdl()).isEqualTo("01016455098396");
        assertThat(filtre.mois()).isEqualTo(1);
        assertThat(filtre.annee()).isEqualTo(2026);
        assertThat(filtre.commune()).isNull();
        assertThat(filtre.anomalie()).isNull();
    }

    @Test
    void conserveLeZeroDeTeteDuPdlMemeCollePauPointDInterrogation() {
        ReleveFilter filtre = extractor.extract(
                "Quelle est la consommation du PDL 01016455098396?");

        assertThat(filtre.pdl()).isEqualTo("01016455098396");
    }

    @Test
    void detecteUnPdlInexistantCommeUnPdl() {
        ReleveFilter filtre = extractor.extract(
                "Quelle est la consommation du PDL 99999999999999 ?");

        assertThat(filtre.pdl()).isEqualTo("99999999999999");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Quel est l'index 1234567890123 ?",
            "Quel est l'index 123456789012345 ?",
            "Quel est le compteur 222478686885 ?"
    })
    void neConfondPasUnNombreQuiNEstPasUnPdlAvecUnPdl(String question) {
        assertThat(extractor.extract(question).pdl()).isNull();
    }

    @Test
    void ignoreLePdlQuandLaQuestionEnCiteDeuxDifferents() {
        ReleveFilter filtre = extractor.extract(
                "Compare 01016455098396 et 01250525979745");

        assertThat(filtre.pdl()).isNull();
    }

    @Test
    void gardeLePdlQuandLaQuestionLeRepeteDeuxFois() {
        ReleveFilter filtre = extractor.extract(
                "Le PDL 01016455098396, oui le 01016455098396");

        assertThat(filtre.pdl()).isEqualTo("01016455098396");
    }

    @Test
    void neTireNiAnneeNiMoisDesChiffresDUnPdl() {
        ReleveFilter filtre = extractor.extract("PDL 20260101234567");

        assertThat(filtre.pdl()).isEqualTo("20260101234567");
        assertThat(filtre.annee()).isNull();
        assertThat(filtre.mois()).isNull();
    }

    @Test
    void detecteLIdentifiantDUnReleveMemeEcritEnMinuscules() {
        assertThat(extractor.extract("Donne le relevé rel-0000123").idReleve())
                .isEqualTo("REL-0000123");
    }

    @Test
    void neDetectePasUnIdentifiantDeReleveIncomplet() {
        assertThat(extractor.extract("Donne le relevé REL-12").idReleve()).isNull();
    }

    @Test
    void detecteUneAnneeSeule() {
        ReleveFilter filtre = extractor.extract("Y a-t-il des anomalies en 2025 ?");

        assertThat(filtre.annee()).isEqualTo(2025);
        assertThat(filtre.mois()).isNull();
    }

    @Test
    void ignoreLAnneeQuandLaQuestionEnCiteDeux() {
        assertThat(extractor.extract("Compare 2025 et 2026").annee()).isNull();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Consommation en février 2025       | 2",
            "Consommation en AOÛT 2025          | 8",
            "Consommation en décembre 2025      | 12",
            "Relevé du 23/01/2026               | 1",
            "Relevé du 5.12.2025                | 12",
            "Relevé du 7-09-2025                | 9"
    })
    void detecteLeMoisParSonNomAvecOuSansAccentOuParUneDateNumerique(
            String question, int moisAttendu) {
        assertThat(extractor.extract(question).mois()).isEqualTo(moisAttendu);
    }

    @Test
    void detecteAussiLAnneeDUneDateNumerique() {
        ReleveFilter filtre = extractor.extract("Relevé du 23/01/2026");

        assertThat(filtre.annee()).isEqualTo(2026);
        assertThat(filtre.mois()).isEqualTo(1);
    }

    @Test
    void ignoreLeMoisQuandLaQuestionEnCiteDeuxDifferents() {
        assertThat(extractor.extract("De janvier à février 2026").mois()).isNull();
    }

    @Test
    void gardeLeMoisQuandLeNomEtLaDateNumeriqueDesignentLeMemeMois() {
        assertThat(extractor.extract("En janvier, le 23/01/2026").mois()).isEqualTo(1);
    }

    @Test
    void neConfondPasMarsAvecLeDebutDeMarseille() {
        ReleveFilter filtre = extractor.extract("Les relevés de Marseille");

        assertThat(filtre.mois()).isNull();
        assertThat(filtre.commune()).isEqualTo("Marseille");
    }

    @Test
    void detecteUneCommuneSansTenirCompteDesAccentsNiDeLaCasse() {
        assertThat(extractor.extract("relevés à NIMES").commune()).isEqualTo("Nîmes");
        assertThat(extractor.extract("relevés à Saint-Etienne").commune())
                .isEqualTo("Saint-Étienne");
    }

    @Test
    void ignoreLaCommuneQuandLaQuestionEnCiteDeux() {
        assertThat(extractor.extract("Lyon ou Brest ?").commune()).isNull();
    }

    @Test
    void detecteLaCommuneEtLAnneeDeLaQuestion9DeLaRecette() {
        ReleveFilter filtre = extractor.extract(
                "Quelle est la consommation totale des compteurs de Lyon en 2025 ?");

        assertThat(filtre.commune()).isEqualTo("Lyon");
        assertThat(filtre.annee()).isEqualTo(2025);
        assertThat(filtre.pdl()).isNull();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Quels compteurs présentent des signes de fraude ?    | SUSPICION_FRAUDE",
            "Compteur shunté chez un client                       | SUSPICION_FRAUDE",
            "Combien de relevés signalent une surconsommation ?   | SURCONSOMMATION",
            "Relevés avec SUSPICION_FRAUDE                        | SUSPICION_FRAUDE",
            "Un compteur muet depuis hier                         | DEFAUT_COMMUNICATION",
            "Un compteur inaccessible                             | COMPTEUR_INACCESSIBLE",
            "Une consommation nulle ce mois-ci                    | CONSOMMATION_NULLE",
            "Un coffret défectueux                                | DEFAUT_MATERIEL",
            "Un index incohérent                                  | INDEX_INCOHERENT",
            "Les relevés sans anomalie                            | AUCUNE"
    })
    void detecteLAnomalieParSonCodeOuParUnSynonyme(
            String question, String codeAttendu) {
        assertThat(extractor.extract(question).anomalie()).isEqualTo(codeAttendu);
    }

    @Test
    void ignoreLAnomalieQuandLaQuestionEnMelangeDeux() {
        assertThat(extractor.extract("fraude ou surconsommation ?").anomalie())
                .isNull();
    }

    @Test
    void neDetecteAucuneAnomaliePourUneQuestionSurLaConsommationSeule() {
        assertThat(extractor.extract(
                "Quelle est la consommation du PDL 01016455098396 ?").anomalie())
                .isNull();
    }

    @Test
    void renvoieUnFiltreVidePourUneQuestionSansCritere() {
        assertThat(extractor.extract("Quelle est la capitale de l'Australie ?")
                .isEmpty()).isTrue();
        assertThat(extractor.extract(
                        "Y a-t-il des relevés impossibles à cause d'un animal ?")
                .isEmpty()).isTrue();
    }
}