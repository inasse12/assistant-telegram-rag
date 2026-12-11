package com.example.releves.config;


import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.Set;

@ConfigurationProperties(prefix = "app.telegram")
public record TelegramProperties(
        @DefaultValue("false") boolean enabled,
        @DefaultValue("") String token,
        @DefaultValue Set<Long> allowedChatIds,
        @DefaultValue("4") int workers,
        @DefaultValue("50") int queueCapacity
) {

    public TelegramProperties {

        if (workers <= 0) {
            throw new IllegalArgumentException(
                    "Le nombre de threads de traitement doit être positif."
            );
        }

        if (queueCapacity <= 0) {
            throw new IllegalArgumentException(
                    "La capacité de la file d'attente doit être positive."
            );
        }

        allowedChatIds = allowedChatIds == null
                ? Set.of()
                : Set.copyOf(allowedChatIds);
    }
}