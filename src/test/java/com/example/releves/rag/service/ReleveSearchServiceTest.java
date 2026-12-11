package com.example.releves.rag.service;

import com.example.releves.config.RagProperties;
import com.example.releves.rag.filter.ReleveFilterBuilder;
import com.example.releves.rag.filter.ReleveFilterDictionary;
import com.example.releves.rag.filter.ReleveFilterExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReleveSearchServiceTest {

    @Mock
    private VectorStore vectorStore;

    private ReleveSearchService service;

    @BeforeEach
    void initialiser() {
        service = new ReleveSearchService(
                vectorStore,
                new ReleveFilterExtractor(
                        new ReleveFilterDictionary(() -> Set.of("Marseille", "Lyon"))),
                new ReleveFilterBuilder(),
                new RagProperties(12, 0.3));
    }

    @Test
    void transmetLeFiltreSurLePdlLeNombreDeDocumentsEtLeSeuilALaRecherche() {
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of());

        service.search("Quelle est la consommation du PDL 01016455098396 ?");

        SearchRequest requete = requeteEnvoyee();
        assertThat(requete.getQuery())
                .isEqualTo("Quelle est la consommation du PDL 01016455098396 ?");
        assertThat(requete.getTopK()).isEqualTo(12);
        assertThat(requete.getSimilarityThreshold()).isEqualTo(0.3);
        assertThat(requete.getFilterExpression()).isEqualTo(
                new FilterExpressionBuilder().eq("pdl", "01016455098396").build());
    }

    @Test
    void combineLePdlLAnneeEtLeMoisDansLeFiltre() {
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of());

        service.search("Consommation du PDL 01016455098396 en janvier 2026");

        FilterExpressionBuilder b = new FilterExpressionBuilder();
        assertThat(requeteEnvoyee().getFilterExpression()).isEqualTo(
                b.and(b.and(b.eq("pdl", "01016455098396"), b.eq("annee", 2026)),
                        b.eq("mois", 1)).build());
    }

    @Test
    void lanceUneRechercheSansFiltreQuandLaQuestionNeCiteAucunCritere() {
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of());

        service.search("Quelle est la capitale de l'Australie ?");

        assertThat(requeteEnvoyee().getFilterExpression()).isNull();
    }

    @Test
    void renvoieLesDocumentsRetrouvesParLaBaseVectorielle() {
        List<Document> trouves = List.of(
                new Document("1", "Relevé A", Map.of()),
                new Document("2", "Relevé B", Map.of()));
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(trouves);

        assertThat(service.search("Y a-t-il des fraudes ?")).isEqualTo(trouves);
    }

    @Test
    void renvoieUneListeVideQuandLaBaseNeTrouveRien() {
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of());

        assertThat(service.search("PDL 99999999999999")).isEmpty();
    }

    @Test
    void refuseUneQuestionVideSansInterrogerLaBase() {
        assertThatThrownBy(() -> service.search("  "))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(vectorStore);
    }

    private SearchRequest requeteEnvoyee() {
        ArgumentCaptor<SearchRequest> captor = ArgumentCaptor.forClass(SearchRequest.class);
        verify(vectorStore).similaritySearch(captor.capture());
        return captor.getValue();
    }
}