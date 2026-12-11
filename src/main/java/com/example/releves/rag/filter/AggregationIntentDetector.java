package com.example.releves.rag.filter;

import com.example.releves.rag.model.AggregationType;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Pattern;


@Component
public class AggregationIntentDetector {

    private static final Pattern MOYENNE =
            Pattern.compile("\\b(moyenne|moyennes|moyen|moyens)\\b");

    private static final Pattern TOTAL =
            Pattern.compile("\\b(total|totale|totaux|totales|somme|cumul|cumule|cumulee)\\b");

    private static final Pattern ENERGIE =
            Pattern.compile("\\b(consommation|consommations|consomme|consommee|consommes|kwh)\\b");

    private static final Pattern COMPTE =
            Pattern.compile("\\b(combien|nombre)\\b");

    private static final Pattern COMPTE_SUJET =
            Pattern.compile(
                    "\\b(combien|nombre)\\s+(total\\s+)?(de|d'|des)\\s*"
                            + "(releves?|compteurs?|pdl|anomalies?|points?|clients?|mesures?)\\b"
            );

    public Optional<AggregationType> detect(String question) {

        if (question == null || question.isBlank()) {
            return Optional.empty();
        }

        String q = ReleveFilterDictionary.normalize(question);

        boolean energie = contient(ENERGIE, q);
        boolean compte = contient(COMPTE, q);

        if (contient(MOYENNE, q) && energie) {
            return Optional.of(AggregationType.MOYENNE);
        }

        if (contient(COMPTE_SUJET, q)) {
            return Optional.of(AggregationType.NOMBRE);
        }

        if ((contient(TOTAL, q) || compte) && energie) {
            return Optional.of(AggregationType.TOTAL);
        }

        if (compte) {
            return Optional.of(AggregationType.NOMBRE);
        }

        return Optional.empty();
    }

    private static boolean contient(Pattern pattern, String text) {
        return pattern.matcher(text).find();
    }
}