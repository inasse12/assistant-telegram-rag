package com.example.releves.rag.filter;

import com.example.releves.rag.model.AggregationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class AggregationIntentDetectorTest {

    private final AggregationIntentDetector detector =
            new AggregationIntentDetector();

    @ParameterizedTest
    @ValueSource(strings = {
            "Quelle est la consommation totale des compteurs de Lyon en 2025 ?",
            "Combien de kWh au total à Lyon en 2025 ?",
            "Combien consomme le PDL 01016455098396 en 2025 ?",
            "Donne-moi la somme des consommations à Brest"
    })
    void reconnaitUneQuestionDeTotal(String question) {
        assertThat(detector.detect(question))
                .contains(AggregationType.TOTAL);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Quelle est la consommation moyenne à Marseille en mars 2025 ?",
            "Consommation moyenne des relevés de Nîmes"
    })
    void reconnaitUneQuestionDeMoyenne(String question) {
        assertThat(detector.detect(question))
                .contains(AggregationType.MOYENNE);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Combien de relevés signalent une surconsommation ?",
            "Combien de PDL ont une consommation nulle ?",
            "Nombre total de relevés à Brest",
            "Combien y a-t-il d'anomalies ?"
    })
    void reconnaitUneQuestionDeComptage(String question) {
        assertThat(detector.detect(question))
                .contains(AggregationType.NOMBRE);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Quelle est la consommation du PDL 01016455098396 en janvier 2026 ?",
            "Quel compteur équipe le PDL 01016455098396 et quelle est sa puissance souscrite ?",
            "En quel mois de 2025 le PDL 01016455098396 a-t-il le plus consommé ?",
            "Quels compteurs présentent des signes de fraude ?",
            "Quelle est la capitale de l'Australie ?"
    })
    void ignoreLesQuestionsQuiRestentDansLeRag(String question) {
        assertThat(detector.detect(question)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void neDetecteRienPourUneQuestionVide(String question) {
        assertThat(detector.detect(question)).isEqualTo(Optional.empty());
    }

    @Test
    void ignoreLesAccentsEtLaCasse() {
        assertThat(detector.detect("COMBIEN DE RELEVÉS signalent une SURCONSOMMATION"))
                .contains(AggregationType.NOMBRE);
    }
}