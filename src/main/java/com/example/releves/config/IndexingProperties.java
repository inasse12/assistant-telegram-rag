
package com.example.releves.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.indexation")
public record IndexingProperties(
        String csvPath,
        int batchSize,
        int limit
) {

    public IndexingProperties {
        if (csvPath == null || csvPath.isBlank()) {
            throw new IllegalArgumentException(
                    "Le chemin du fichier CSV est obligatoire."
            );
        }

        if (batchSize <= 0) {
            throw new IllegalArgumentException(
                    "La taille des lots doit être supérieure à zéro."
            );
        }

        if (limit < 0) {
            throw new IllegalArgumentException(
                    "La limite ne peut pas être négative."
            );
        }
    }
}
