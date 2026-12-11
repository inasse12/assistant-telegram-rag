package com.example.releves.rag.service;

import com.example.releves.rag.filter.AggregationIntentDetector;
import com.example.releves.rag.filter.ReleveFilterExtractor;
import com.example.releves.rag.formatter.ReleveStatsFormatter;
import com.example.releves.rag.model.AggregationType;
import com.example.releves.rag.model.ReleveFilter;
import com.example.releves.rag.model.ReleveStats;
import com.example.releves.rag.repository.ReleveStatsRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Outil SQL : répond exactement aux questions de total, de moyenne et
 * de comptage, sans passer par le LLM.
 */
@Service
public class AggregationService {

    private static final Logger log =
            LoggerFactory.getLogger(AggregationService.class);

    private final AggregationIntentDetector detector;
    private final ReleveFilterExtractor filterExtractor;
    private final ReleveStatsRepository repository;
    private final ReleveStatsFormatter formatter;

    public AggregationService(
            AggregationIntentDetector detector,
            ReleveFilterExtractor filterExtractor,
            ReleveStatsRepository repository,
            ReleveStatsFormatter formatter
    ) {
        this.detector = detector;
        this.filterExtractor = filterExtractor;
        this.repository = repository;
        this.formatter = formatter;
    }

    public Optional<String> answer(String question) {

        Optional<AggregationType> type = detector.detect(question);

        if (type.isEmpty()) {
            return Optional.empty();
        }

        ReleveFilter filter = filterExtractor.extract(question);

        long start = System.nanoTime();

        try {

            ReleveStats stats = repository.compute(filter);

            log.info(
                    "Agrégation SQL | Type : {} | Filtre : {} | "
                            + "Relevés : {} | Durée : {} ms",
                    type.get(),
                    filter,
                    stats.nombreReleves(),
                    (System.nanoTime() - start) / 1_000_000
            );

            return Optional.of(formatter.format(type.get(), filter, stats));

        } catch (DataAccessException e) {

            log.warn(
                    "Agrégation SQL impossible, repli sur le RAG : {}",
                    e.getMessage()
            );

            return Optional.empty();
        }
    }
}