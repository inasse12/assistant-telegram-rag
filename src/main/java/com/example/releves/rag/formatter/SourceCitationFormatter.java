package com.example.releves.rag.formatter;

import org.springframework.ai.document.Document;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public final class SourceCitationFormatter {

    private static final int MAX_SOURCES = 3;

    private static final Pattern ID_RELEVE = Pattern.compile("REL-\\d{7}");

    private static final Pattern DATE_RELEVE =
            Pattern.compile("effectué le (\\d{2}/\\d{2}/\\d{4})");

    private static final Pattern SECTION_SOURCES =
            Pattern.compile("(?is)\\s*\\**\\s*sources\\s*:\\s*\\**.*");

    private static final Pattern KWH_REPONSE =
            Pattern.compile("(\\d[\\d\\s\\u00a0\\u202f]*)\\s*kWh");

    private SourceCitationFormatter() {
    }

    public static String normalize(String answer, List<Document> documents) {

        if (answer == null || documents == null || documents.isEmpty()) {
            return answer;
        }

        Map<String, Document> parId = new LinkedHashMap<>();
        for (Document document : documents) {
            Object id = document.getMetadata().get("id_releve");
            if (id != null) {
                parId.put(id.toString(), document);
            }
        }

        Matcher section = SECTION_SOURCES.matcher(answer);

        if (!section.find()) {
            return remplacerIdentifiants(answer, parId);
        }

        String corps = answer.substring(0, section.start()).stripTrailing();
        String sources = answer.substring(section.start());

        List<Document> cites = new ArrayList<>();
        Matcher id = ID_RELEVE.matcher(sources);
        while (id.find()) {
            Document document = parId.get(id.group());
            if (document != null && !cites.contains(document)) {
                cites.add(document);
            }
        }

        if (cites.isEmpty()) {
            return remplacerIdentifiants(corps, parId) + "\n\n"
                    + nettoyerSection(sources);
        }

        List<Document> retenus = filtrer(corps, cites);

        StringBuilder result = new StringBuilder(
                remplacerIdentifiants(corps, parId));
        result.append("\n\nSources :");
        Set<String> deja = new HashSet<>();
        for (Document document : retenus) {
            String ligne = citation(document);
            if (ligne != null && deja.add(ligne)) {
                result.append("\n- ").append(ligne);
            }
            if (deja.size() == MAX_SOURCES) {
                break;
            }
        }
        return result.toString();
    }

    private static List<Document> filtrer(String corps, List<Document> cites) {

        Set<String> valeurs = new HashSet<>();
        Matcher kwh = KWH_REPONSE.matcher(corps);
        while (kwh.find()) {
            valeurs.add(kwh.group(1).replaceAll("[\\s\\u00a0\\u202f]", ""));
        }

        List<Document> retenus = new ArrayList<>();
        for (Document document : cites) {
            String texte = document.getText() == null ? "" : document.getText();
            for (String valeur : valeurs) {
                if (texte.matches("(?s).*\\best de " + valeur + " kWh.*")) {
                    retenus.add(document);
                    break;
                }
            }
        }

        if (retenus.isEmpty()) {
            retenus.add(cites.get(0));
        }
        return retenus;
    }

    private static String remplacerIdentifiants(String texte,
                                                Map<String, Document> parId) {
        Matcher matcher = ID_RELEVE.matcher(texte);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            Document document = parId.get(matcher.group());
            String citation = document == null ? null : citation(document);
            matcher.appendReplacement(result, Matcher.quoteReplacement(
                    citation == null ? matcher.group() : citation));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private static String nettoyerSection(String sources) {
        return sources.strip().replace(", relevé du ", ", ");
    }

    private static String citation(Document document) {
        Object pdl = document.getMetadata().get("pdl");
        String texte = document.getText() == null ? "" : document.getText();
        Matcher date = DATE_RELEVE.matcher(texte);
        if (pdl == null || !date.find()) {
            return null;
        }
        return "PDL " + pdl + ", " + date.group(1);
    }
}