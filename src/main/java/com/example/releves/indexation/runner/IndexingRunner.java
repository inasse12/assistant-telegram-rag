package com.example.releves.indexation.runner;

import com.example.releves.indexation.service.ReleveIndexingService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.indexation", name = "enabled", havingValue = "true")
public class IndexingRunner implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(IndexingRunner.class);

    private final ReleveIndexingService indexingService;

    public IndexingRunner(
            ReleveIndexingService indexingService
    ) {
        this.indexingService = indexingService;
    }

    @Override
    public void run(String... args) throws Exception {

        log.info("Lancement manuel de l'indexation.");

        indexingService.index();

        log.info("Indexation terminée avec succès.");
    }
}