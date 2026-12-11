package com.example.releves.indexation.service;


import com.example.releves.indexation.model.BatchResult;
import com.example.releves.indexation.repository.VectorStoreRepository;
import com.example.releves.indexation.retry.IndexingRetryPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class BatchIndexingService {

    private static final Logger log =
            LoggerFactory.getLogger(BatchIndexingService.class);

    private final VectorStore vectorStore;
    private final VectorStoreRepository repository;
    private final IndexingRetryPolicy retryPolicy;
    private final TransactionTemplate transactionTemplate;

    public BatchIndexingService(
            VectorStore vectorStore,
            VectorStoreRepository repository,
            IndexingRetryPolicy retryPolicy,
            PlatformTransactionManager transactionManager
    ) {
        this.vectorStore = vectorStore;
        this.repository = repository;
        this.retryPolicy = retryPolicy;

        this.transactionTemplate =
                new TransactionTemplate(transactionManager);

        this.transactionTemplate.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW
        );
    }

    public BatchResult indexBatch(
            List<Document> documents,
            long batchNumber
    ) {

        if (documents.isEmpty()) {
            return new BatchResult(0, 0);
        }

        try {

            return retryPolicy.execute(
                    () -> executeTransaction(documents),
                    batchNumber
            );

        } catch (RuntimeException exception) {

            log.error(
                    "Échec définitif du lot {}. "
                            + "Identifiants concernés : {}",
                    batchNumber,
                    documents.stream()
                            .map(Document::getId)
                            .toList(),
                    exception
            );

            throw new IllegalStateException(
                    "Échec définitif du lot " + batchNumber,
                    exception
            );
        }
    }

    private BatchResult executeTransaction(
            List<Document> documents
    ) {

        return Objects.requireNonNull(
                transactionTemplate.execute(
                        status -> insertMissingDocuments(documents)
                )
        );
    }

    private BatchResult insertMissingDocuments(
            List<Document> documents
    ) {

        List<String> ids = documents.stream()
                .map(Document::getId)
                .toList();

        Set<String> existingIds = new HashSet<>(
                repository.findExistingIds(ids)
        );

        List<Document> missingDocuments =
                new ArrayList<>();

        for (Document document : documents) {

            if (existingIds.add(document.getId())) {
                missingDocuments.add(document);
            }
        }

        if (!missingDocuments.isEmpty()) {
            vectorStore.add(missingDocuments);
        }

        return new BatchResult(
                missingDocuments.size(),
                documents.size() - missingDocuments.size()
        );
    }
}
