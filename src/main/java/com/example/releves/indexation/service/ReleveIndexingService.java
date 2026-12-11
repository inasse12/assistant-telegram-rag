package com.example.releves.indexation.service;


import com.example.releves.config.IndexingProperties;
import com.example.releves.indexation.model.BatchResult;
import com.example.releves.indexation.model.IndexingProgress;
import com.example.releves.indexation.model.IndexingResult;
import com.example.releves.indexation.repository.VectorStoreRepository;
import com.example.releves.releve.mapper.ReleveDocumentMapper;
import com.example.releves.releve.reader.ReleveCsvReader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class ReleveIndexingService {

    private static final Logger log =
            LoggerFactory.getLogger(ReleveIndexingService.class);

    private final ReleveCsvReader csvReader;
    private final ReleveDocumentMapper documentMapper;
    private final BatchIndexingService batchIndexingService;
    private final VectorStoreRepository repository;
    private final IndexingProperties properties;

    private final AtomicBoolean indexingRunning =
            new AtomicBoolean(false);

    public ReleveIndexingService(
            ReleveCsvReader csvReader,
            ReleveDocumentMapper documentMapper,
            BatchIndexingService batchIndexingService,
            VectorStoreRepository repository,
            IndexingProperties properties
    ) {
        this.csvReader = csvReader;
        this.documentMapper = documentMapper;
        this.batchIndexingService = batchIndexingService;
        this.repository = repository;
        this.properties = properties;
    }

    public IndexingResult index() throws IOException {

        if (!indexingRunning.compareAndSet(false, true)) {
            throw new IllegalStateException(
                    "Une indexation est déjà en cours."
            );
        }

        try {
            return executeIndexation();

        } finally {
            indexingRunning.set(false);
        }
    }

    private IndexingResult executeIndexation()
            throws IOException {

        Path csvPath = Path.of(properties.csvPath());

        long expectedTotal = calculateExpectedTotal(csvPath);

        IndexingProgress progress =
                new IndexingProgress(expectedTotal);

        List<Document> batch =
                new ArrayList<>(properties.batchSize());

        log.info(
                "Début de l'indexation | "
                        + "Fichier : {} | Taille des lots : {} | "
                        + "Relevés prévus : {}",
                csvPath,
                properties.batchSize(),
                expectedTotal
        );

        try {

            ReleveCsvReader.ReadSummary summary =
                    csvReader.read(
                            csvPath,
                            releve -> {

                                batch.add(
                                        documentMapper.toDocument(releve)
                                );

                                if (batch.size()
                                        >= properties.batchSize()) {

                                    processBatch(batch, progress);
                                }
                            },
                            rejectedLine -> {},
                            properties.limit()
                    );


            processBatch(batch, progress);

            IndexingResult result = progress.toResult(
                    summary.rejectedCount(),
                    repository.getTableSize()
            );

            log.info("Bilan de l'indexation : {}", result);

            return result;

        } catch (RuntimeException | IOException exception) {

            progress.logFailure(exception);

            throw exception;
        }
    }

    private void processBatch(
            List<Document> batch,
            IndexingProgress progress
    ) {

        if (batch.isEmpty()) {
            return;
        }

        BatchResult result = batchIndexingService.indexBatch(
                List.copyOf(batch),
                progress.nextBatchNumber()
        );

        progress.recordBatch(result);

        batch.clear();
    }

    private long calculateExpectedTotal(Path csvPath)
            throws IOException {

        long totalLines = csvReader.countDataLines(csvPath);

        return properties.limit() > 0
                ? Math.min(properties.limit(), totalLines)
                : totalLines;
    }
}