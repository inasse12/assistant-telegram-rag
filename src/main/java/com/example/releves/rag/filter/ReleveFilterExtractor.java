package com.example.releves.rag.filter;

import com.example.releves.rag.model.ReleveFilter;

import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ReleveFilterExtractor {

    private static final Pattern ID_RELEVE_PATTERN =
            Pattern.compile(
                    "\\bREL-\\d{7}\\b",
                    Pattern.CASE_INSENSITIVE
            );

    private static final Pattern PDL_PATTERN =
            Pattern.compile(
                    "(?<!\\d)\\d{14}(?!\\d)"
            );

    private static final Pattern YEAR_PATTERN =
            Pattern.compile(
                    "\\b(?:19|20)\\d{2}\\b"
            );

    private static final Pattern NUMERIC_DATE_PATTERN =
            Pattern.compile(
                    "\\b\\d{1,2}[/.-](0?[1-9]|1[0-2])"
                            + "[/.-](?:19|20)\\d{2}\\b"
            );

    private final ReleveFilterDictionary dictionary;

    public ReleveFilterExtractor(
            ReleveFilterDictionary dictionary
    ) {

        this.dictionary = dictionary;
    }

    public ReleveFilter extract(String question) {

        if (question == null || question.isBlank()) {

            throw new IllegalArgumentException(
                    "La question est obligatoire."
            );
        }

        String normalizedQuestion =
                ReleveFilterDictionary.normalize(question);

        return new ReleveFilter(

                extractIdReleve(question),

                extractPdl(question),

                extractYear(normalizedQuestion),

                extractMonth(normalizedQuestion),

                extractCommune(normalizedQuestion),

                extractAnomalie(normalizedQuestion)
        );
    }

    private String extractIdReleve(String question) {

        return extractUniqueMatch(
                ID_RELEVE_PATTERN,
                question.toUpperCase(Locale.ROOT)
        );
    }

    private String extractPdl(String question) {

        return extractUniqueMatch(
                PDL_PATTERN,
                question
        );
    }

    private Integer extractYear(String question) {

        String year = extractUniqueMatch(
                YEAR_PATTERN,
                question
        );

        return year == null
                ? null
                : Integer.valueOf(year);
    }

    private Integer extractMonth(String question) {

        Set<Integer> matches =
                new LinkedHashSet<>();

        dictionary.months().forEach((month, value) -> {

            if (containsExpression(question, month)) {
                matches.add(value);
            }
        });

        Matcher dateMatcher =
                NUMERIC_DATE_PATTERN.matcher(question);

        while (dateMatcher.find()) {

            matches.add(
                    Integer.valueOf(dateMatcher.group(1))
            );
        }

        return uniqueValue(matches);
    }

    private String extractCommune(String question) {

        Set<String> matches =
                new LinkedHashSet<>();

        dictionary.communes().forEach(
                (normalizedCommune, originalCommune) -> {

                    if (containsExpression(
                            question,
                            normalizedCommune
                    )) {

                        matches.add(originalCommune);
                    }
                }
        );

        return uniqueValue(matches);
    }

    private String extractAnomalie(String question) {

        Set<String> matches =
                new LinkedHashSet<>();

        for (var entry : dictionary.anomalies().entrySet()) {

            String anomalyCode = entry.getKey();

            String normalizedCode =
                    ReleveFilterDictionary.normalize(
                            anomalyCode
                    );

            if (!anomalyCode.equals("AUCUNE")
                    && containsExpression(
                    question,
                    normalizedCode
            )) {

                matches.add(anomalyCode);
            }

            for (String synonym : entry.getValue()) {

                if (containsExpression(question, synonym)) {

                    matches.add(anomalyCode);

                    break;
                }
            }
        }

        return uniqueValue(matches);
    }

    private String extractUniqueMatch(
            Pattern pattern,
            String question
    ) {

        Matcher matcher = pattern.matcher(question);

        Set<String> matches =
                new LinkedHashSet<>();

        while (matcher.find()) {

            matches.add(matcher.group());
        }

        return uniqueValue(matches);
    }

    private boolean containsExpression(
            String question,
            String expression
    ) {

        String regex =
                "(?<![\\p{L}\\p{N}])"
                        + Pattern.quote(expression)
                        + "(?![\\p{L}\\p{N}])";

        return Pattern.compile(regex)
                .matcher(question)
                .find();
    }

    private <T> T uniqueValue(Set<T> values) {

        return values.size() == 1
                ? values.iterator().next()
                : null;
    }
}