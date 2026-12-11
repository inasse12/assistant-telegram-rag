package com.example.releves.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rag")
public record RagProperties(
        int topK,
        double similarityThreshold
) {

    public RagProperties {

        if (topK <= 0) {
            throw new IllegalArgumentException(
                    "topK doit être strictement positif."
            );
        }

        if (!Double.isFinite(similarityThreshold)
                || similarityThreshold < 0
                || similarityThreshold > 1) {

            throw new IllegalArgumentException(
                    "Le seuil de similarité doit être compris entre 0 et 1."
            );
        }
    }
}