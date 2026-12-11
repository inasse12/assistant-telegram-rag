package com.example.releves.indexation.service;

import com.example.releves.config.IndexingProperties;
import com.example.releves.indexation.model.BatchResult;
import com.example.releves.indexation.model.IndexingResult;
import com.example.releves.indexation.repository.VectorStoreRepository;
import com.example.releves.releve.mapper.ReleveDocumentMapper;
import com.example.releves.releve.model.Anomalie;
import com.example.releves.releve.model.OptionTarifaire;
import com.example.releves.releve.model.Releve;
import com.example.releves.releve.model.Segment;
import com.example.releves.releve.model.TypeCompteur;
import com.example.releves.releve.model.TypeReleve;
import com.example.releves.releve.reader.ReleveCsvReader;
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

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReleveIndexingServiceTest {

    private static final Path CSV = Path.of("data/releves.csv");

    @Mock
    private ReleveCsvReader csvReader;

    @Mock
    private ReleveDocumentMapper documentMapper;

    @Mock
    private BatchIndexingService batchIndexingService;

    @Mock
    private VectorStoreRepository repository;

    @Captor
    private ArgumentCaptor<List<Document>> lots;

    @Captor
    private ArgumentCaptor<Long> numerosDeLot;

    @BeforeEach
    void initialiser() {
        when(documentMapper.toDocument(any(Releve.class))).thenAnswer(invocation -> {
            Releve releve = invocation.getArgument(0);
            return new Document(releve.idReleve(), "texte", Map.of());
        });
        when(batchIndexingService.indexBatch(anyList(), anyLong()))
                .thenAnswer(invocation -> {
                    List<?> lot = invocation.getArgument(0);
                    return new BatchResult(lot.size(), 0);
                });
        when(repository.getTableSize()).thenReturn(8_192L);
    }

    @Test
    void decoupe1250RelevesEnTroisLotsDe500500Et250() throws Exception {
        lireReleves(1_250, 0);

        service(500, 0).index();

        verify(batchIndexingService, times(3))
                .indexBatch(lots.capture(), numerosDeLot.capture());
        assertThat(lots.getAllValues()).extracting(List::size)
                .containsExactly(500, 500, 250);
        assertThat(numerosDeLot.getAllValues()).containsExactly(1L, 2L, 3L);
    }

    @Test
    void n_envoiePasDeLotVideQuandLeNombreDeRelevesEstUnMultipleDeLaTailleDeLot()
            throws Exception {
        lireReleves(1_000, 0);

        service(500, 0).index();

        verify(batchIndexingService, times(2)).indexBatch(anyList(), anyLong());
    }

    @Test
    void n_indexeRienQuandLeFichierNeContientAucunReleve() throws Exception {
        lireReleves(0, 0);

        IndexingResult resultat = service(500, 0).index();

        verify(batchIndexingService, never()).indexBatch(anyList(), anyLong());
        assertThat(resultat.indexedCount()).isZero();
    }

    @Test
    void transmetLaLimiteConfigureeAuLecteurCsv() throws Exception {
        lireReleves(20, 0);

        service(500, 20).index();

        verify(csvReader).read(eq(CSV), any(), any(), eq(20));
    }

    @Test
    void lisToutLeFichierQuandLaLimiteVautZero() throws Exception {
        lireReleves(10, 0);

        service(500, 0).index();

        verify(csvReader).read(eq(CSV), any(), any(), eq(0));
    }

    @Test
    void rapporteLesCompteursLesRejetsEtLaTailleDeLaTable() throws Exception {
        lireReleves(1_250, 4);

        IndexingResult resultat = service(500, 0).index();

        assertThat(resultat.indexedCount()).isEqualTo(1_250);
        assertThat(resultat.skippedCount()).isZero();
        assertThat(resultat.rejectedCount()).isEqualTo(4);
        assertThat(resultat.tableSizeBytes()).isEqualTo(8_192);
    }

    @Test
    void comptabiliseLesRelevesDejaIndexesCommeIgnoresSansLesRecompterCommeIndexes()
            throws Exception {
        lireReleves(600, 0);
        when(batchIndexingService.indexBatch(anyList(), anyLong()))
                .thenAnswer(invocation -> {
                    List<?> lot = invocation.getArgument(0);
                    return new BatchResult(0, lot.size());
                });

        IndexingResult resultat = service(500, 0).index();

        assertThat(resultat.indexedCount()).isZero();
        assertThat(resultat.skippedCount()).isEqualTo(600);
    }

    @Test
    void arreteL_indexationEtPropageL_erreurQuandUnLotEchoueDefinitivement()
            throws Exception {
        lireReleves(1_000, 0);
        when(batchIndexingService.indexBatch(anyList(), anyLong()))
                .thenThrow(new IllegalStateException("Échec définitif du lot 1"));

        assertThatThrownBy(() -> service(500, 0).index())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Échec définitif du lot 1");

        verify(batchIndexingService, times(1)).indexBatch(anyList(), anyLong());
        verify(repository, never()).getTableSize();
    }

    @Test
    void propageL_erreurDeLectureDuFichier() throws Exception {
        when(csvReader.countDataLines(any(Path.class)))
                .thenThrow(new IOException("fichier introuvable"));

        assertThatThrownBy(() -> service(500, 0).index())
                .isInstanceOf(IOException.class)
                .hasMessage("fichier introuvable");

        verify(batchIndexingService, never()).indexBatch(anyList(), anyLong());
    }

    @Test
    void autoriseUneNouvelleIndexationApresUnEchec() throws Exception {
        when(csvReader.countDataLines(any(Path.class))).thenReturn(10L);
        when(csvReader.read(any(Path.class), any(), any(), anyInt()))
                .thenThrow(new IllegalStateException("panne"))
                .thenReturn(new ReleveCsvReader.ReadSummary(0, 0));
        ReleveIndexingService service = service(500, 0);

        assertThatThrownBy(service::index).isInstanceOf(IllegalStateException.class);

        assertThat(service.index().indexedCount()).isZero();
    }

    @Test
    void refuseUneSecondeIndexationPendantQuUneAutreEstEnCours() throws Exception {
        CountDownLatch demarree = new CountDownLatch(1);
        CountDownLatch liberation = new CountDownLatch(1);
        when(csvReader.countDataLines(any(Path.class))).thenReturn(10L);
        when(csvReader.read(any(Path.class), any(), any(), anyInt()))
                .thenAnswer(invocation -> {
                    demarree.countDown();
                    liberation.await(5, TimeUnit.SECONDS);
                    return new ReleveCsvReader.ReadSummary(0, 0);
                });
        ReleveIndexingService service = service(500, 0);
        ExecutorService executor = Executors.newSingleThreadExecutor();

        try {
            Future<IndexingResult> premiere = executor.submit(service::index);
            assertThat(demarree.await(2, TimeUnit.SECONDS)).isTrue();

            assertThatThrownBy(service::index)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Une indexation est déjà en cours.");

            liberation.countDown();
            assertThat(premiere.get(5, TimeUnit.SECONDS)).isNotNull();
        } finally {
            liberation.countDown();
            executor.shutdownNow();
        }
    }

    private ReleveIndexingService service(int tailleDeLot, int limite) {
        return new ReleveIndexingService(
                csvReader, documentMapper, batchIndexingService, repository,
                new IndexingProperties(CSV.toString(), tailleDeLot, limite));
    }

    private void lireReleves(int nombre, long rejetes) throws IOException {
        when(csvReader.countDataLines(any(Path.class))).thenReturn((long) nombre);
        when(csvReader.read(any(Path.class), any(), any(), anyInt()))
                .thenAnswer(invocation -> {
                    Consumer<Releve> traitement = invocation.getArgument(1);
                    for (int i = 1; i <= nombre; i++) {
                        traitement.accept(releve(i));
                    }
                    return new ReleveCsvReader.ReadSummary(nombre, rejetes);
                });
    }

    private static Releve releve(int numero) {
        return new Releve(
                "REL-%07d".formatted(numero),
                "01016455098396",
                "222478686885",
                TypeCompteur.LINKY_MONOPHASE,
                Segment.RESIDENTIEL,
                "Marseille",
                "13000",
                9,
                OptionTarifaire.BASE,
                LocalDate.of(2025, 1, 23),
                TypeReleve.TELERELEVE,
                1_000,
                null,
                null,
                711,
                Anomalie.AUCUNE,
                null);
    }
}