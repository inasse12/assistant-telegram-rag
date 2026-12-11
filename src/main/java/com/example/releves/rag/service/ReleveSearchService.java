package com.example.releves.rag.service;

import com.example.releves.config.RagProperties;
import com.example.releves.rag.filter.ReleveFilterBuilder;
import com.example.releves.rag.filter.ReleveFilterExtractor;
import com.example.releves.rag.model.ReleveFilter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReleveSearchService {

    private static final Logger log =
            LoggerFactory.getLogger(ReleveSearchService.class);

    private final VectorStore vectorStore;
    private final ReleveFilterExtractor filterExtractor;
    private final ReleveFilterBuilder filterBuilder;
    private final RagProperties properties;

    public ReleveSearchService(
            VectorStore vectorStore,
            ReleveFilterExtractor filterExtractor,
            ReleveFilterBuilder filterBuilder,
            RagProperties properties
    ) {
        this.vectorStore = vectorStore;
        this.filterExtractor = filterExtractor;
        this.filterBuilder = filterBuilder;
        this.properties = properties;
    }

    public List<Document> search(String question) {

        long startTime = System.nanoTime();


        ReleveFilter filter = filterExtractor.extract(question);


        SearchRequest request = buildSearchRequest(question, filter);


        List<Document> documents =
                vectorStore.similaritySearch(request);


        long durationMillis =
                (System.nanoTime() - startTime) / 1_000_000;


        log.info(
                "Recherche RAG | Filtre actif : {} | "
                        + "TopK : {} | Seuil : {} | "
                        + "Documents retrouvés : {} | Durée : {} ms",
                !filter.isEmpty(),
                properties.topK(),
                properties.similarityThreshold(),
                documents.size(),
                durationMillis
        );

        return documents;
    }

    private SearchRequest buildSearchRequest(
            String question,
            ReleveFilter filter
    ) {

        var requestBuilder = SearchRequest.builder()
                .query(question)
                .topK(properties.topK())
                .similarityThreshold(properties.similarityThreshold());

        Filter.Expression expression = filterBuilder.build(filter);

        if (expression != null) {
            requestBuilder.filterExpression(expression);
        }

        return requestBuilder.build();
    }
}