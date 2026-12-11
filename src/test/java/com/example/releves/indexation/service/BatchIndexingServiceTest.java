package com.example.releves.indexation.service;

import com.example.releves.indexation.model.BatchResult;
import com.example.releves.indexation.repository.VectorStoreRepository;
import com.example.releves.indexation.retry.IndexingRetryPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BatchIndexingServiceTest {

    @Mock
    private VectorStore vectorStore;

    @Mock
    private VectorStoreRepository repository;

    @Mock
    private PlatformTransactionManager transactionManager;

    @Mock
    private TransactionStatus status;

    @Captor
    private ArgumentCaptor<List<Document>> documentsAjoutes;

    private BatchIndexingService service;

    @BeforeEach
    void initialiser() {
        when(transactionManager.getTransaction(any())).thenReturn(status);
        when(repository.findExistingIds(anyList())).thenReturn(Set.of());

        service = new BatchIndexingService(
                vectorStore, repository,
                new PolitiqueSansAttente(), transactionManager);
    }

    @Test
    void neFaitRienQuandLeLotEstVide() {
        BatchResult resultat = service.indexBatch(List.of(), 1);

        assertThat(resultat).isEqualTo(new BatchResult(0, 0));
        verifyNoInteractions(vectorStore, repository, transactionManager);
    }

    @Test
    void ajouteTousLesDocumentsQuAucunNExisteDansLaBase() {
        List<Document> lot = List.of(document("id-1"), document("id-2"));

        BatchResult resultat = service.indexBatch(lot, 1);

        assertThat(resultat).isEqualTo(new BatchResult(2, 0));
        verify(vectorStore).add(documentsAjoutes.capture());
        assertThat(documentsAjoutes.getValue()).extracting(Document::getId)
                .containsExactly("id-1", "id-2");
    }

    @Test
    void ignoreLesDocumentsDejaPresentsPourNePasCreerDeDoublons() {
        when(repository.findExistingIds(anyList())).thenReturn(Set.of("id-1"));

        BatchResult resultat = service.indexBatch(
                List.of(document("id-1"), document("id-2")), 1);

        assertThat(resultat).isEqualTo(new BatchResult(1, 1));
        verify(vectorStore).add(documentsAjoutes.capture());
        assertThat(documentsAjoutes.getValue()).extracting(Document::getId)
                .containsExactly("id-2");
    }

    @Test
    void n_appellePasLeVectorStoreQuandToutEstDejaIndexe() {
        when(repository.findExistingIds(anyList()))
                .thenReturn(Set.of("id-1", "id-2"));

        BatchResult resultat = service.indexBatch(
                List.of(document("id-1"), document("id-2")), 1);

        assertThat(resultat).isEqualTo(new BatchResult(0, 2));
        verify(vectorStore, never()).add(anyList());
    }

    @Test
    void neGardeQuUnSeulDocumentQuandUnIdentifiantApparaitDeuxFoisDansLeLot() {
        BatchResult resultat = service.indexBatch(
                List.of(document("id-1"), document("id-1")), 1);

        assertThat(resultat).isEqualTo(new BatchResult(1, 1));
        verify(vectorStore).add(documentsAjoutes.capture());
        assertThat(documentsAjoutes.getValue()).hasSize(1);
    }

    @Test
    void valideLaTransactionQuandLeLotReussit() {
        service.indexBatch(List.of(document("id-1")), 1);

        verify(transactionManager).commit(status);
        verify(transactionManager, never()).rollback(any());
    }

    @Test
    void ouvreUneNouvelleTransactionPourChaqueLot() {
        service.indexBatch(List.of(document("id-1")), 1);

        ArgumentCaptor<TransactionDefinition> definition =
                ArgumentCaptor.forClass(TransactionDefinition.class);
        verify(transactionManager).getTransaction(definition.capture());
        assertThat(definition.getValue().getPropagationBehavior())
                .isEqualTo(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Test
    void reessaieLeLotApresUneErreurTemporaireDeLaBase() {
        doThrow(new DataAccessResourceFailureException("base indisponible"))
                .doNothing()
                .when(vectorStore).add(anyList());

        BatchResult resultat = service.indexBatch(List.of(document("id-1")), 1);

        assertThat(resultat).isEqualTo(new BatchResult(1, 0));
        verify(vectorStore, times(2)).add(anyList());
        verify(transactionManager).rollback(status);
        verify(transactionManager).commit(status);
    }

    @Test
    void abandonneLeLotApresQuatreTentativesEtEnIndiqueLeNumero() {
        DataAccessResourceFailureException cause =
                new DataAccessResourceFailureException("base indisponible");
        doThrow(cause).when(vectorStore).add(anyList());

        assertThatThrownBy(() -> service.indexBatch(List.of(document("id-1")), 3))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Échec définitif du lot 3")
                .hasCause(cause);

        verify(vectorStore, times(4)).add(anyList());
        verify(transactionManager, times(4)).rollback(status);
    }

    @Test
    void neReessaiePasLeLotQuandL_erreurNEstPasTemporaire() {
        doThrow(new IllegalArgumentException("données invalides"))
                .when(vectorStore).add(anyList());

        assertThatThrownBy(() -> service.indexBatch(List.of(document("id-1")), 5))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Échec définitif du lot 5")
                .hasCauseInstanceOf(IllegalArgumentException.class);

        verify(vectorStore, times(1)).add(anyList());
    }

    private static Document document(String id) {
        return new Document(id, "texte du relevé", Map.of());
    }

    private static class PolitiqueSansAttente extends IndexingRetryPolicy {

        @Override
        protected void waitBeforeRetry(long delayMillis) {
            // Pas d'attente réelle dans les tests.
        }
    }
}