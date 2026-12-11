package com.example.releves.rag.service;

import com.example.releves.rag.filter.AggregationIntentDetector;
import com.example.releves.rag.filter.ReleveFilterExtractor;
import com.example.releves.rag.formatter.ReleveStatsFormatter;
import com.example.releves.rag.model.ReleveFilter;
import com.example.releves.rag.model.ReleveStats;
import com.example.releves.rag.repository.ReleveStatsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AggregationServiceTest {

    private static final String QUESTION_TOTAL =
            "Quelle est la consommation totale des compteurs de Lyon en 2025 ?";

    private static final ReleveFilter FILTRE_LYON =
            new ReleveFilter(null, null, 2025, null, "Lyon", null);

    @Mock
    private ReleveFilterExtractor filterExtractor;

    @Mock
    private ReleveStatsRepository repository;

    private AggregationService service() {
        return new AggregationService(
                new AggregationIntentDetector(),
                filterExtractor,
                repository,
                new ReleveStatsFormatter());
    }

    @Test
    void calculeExactementUnTotalSansPasserParLeModele() {
        when(filterExtractor.extract(QUESTION_TOTAL)).thenReturn(FILTRE_LYON);
        when(repository.compute(FILTRE_LYON))
                .thenReturn(new ReleveStats(1800, 150, 1_381_288));

        assertThat(service().answer(QUESTION_TOTAL)).contains(
                "La consommation totale des relevés à Lyon en 2025 "
                        + "est de 1 381 288 kWh (1 800 relevés, 150 PDL).");
    }

    @Test
    void laisseLeRagRepondreQuandLaQuestionNEstPasUneAgregation() {
        assertThat(service().answer(
                "Quelle est la consommation du PDL 01016455098396 en janvier 2026 ?"))
                .isEmpty();

        verifyNoInteractions(filterExtractor, repository);
    }

    @Test
    void sReplieSurLeRagQuandLaBaseEstInjoignable() {
        when(filterExtractor.extract(QUESTION_TOTAL)).thenReturn(FILTRE_LYON);
        when(repository.compute(FILTRE_LYON))
                .thenThrow(new DataAccessResourceFailureException("base arrêtée"));

        assertThat(service().answer(QUESTION_TOTAL)).isEmpty();
    }
}