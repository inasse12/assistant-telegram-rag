package com.example.releves.rag.repository;

import com.example.releves.rag.model.ReleveFilter;

import java.util.ArrayList;
import java.util.List;

/**
 * Construit la requête d'agrégation. Seules des colonnes connues sont
 * utilisées et toutes les valeurs passent par des paramètres liés :
 * aucun texte de la question n'est jamais concaténé dans le SQL.
 */
public final class ReleveStatsQuery {

    private static final String CONSOMMATION_REGEX =
            "précédent est de ([0-9]+) kWh";

    private ReleveStatsQuery() {
    }

    public record SqlQuery(String sql, List<Object> parameters) {
    }

    public static SqlQuery build(String qualifiedTable, ReleveFilter filter) {

        List<String> conditions = new ArrayList<>();
        List<Object> parameters = new ArrayList<>();

        addCondition(conditions, parameters,
                "metadata ->> 'id_releve' = ?", filter.idReleve());
        addCondition(conditions, parameters,
                "metadata ->> 'pdl' = ?", filter.pdl());
        addCondition(conditions, parameters,
                "metadata ->> 'annee' = ?", asText(filter.annee()));
        addCondition(conditions, parameters,
                "metadata ->> 'mois' = ?", asText(filter.mois()));
        addCondition(conditions, parameters,
                "metadata ->> 'commune' = ?", filter.commune());
        addCondition(conditions, parameters,
                "metadata ->> 'anomalie' = ?", filter.anomalie());

        String where = conditions.isEmpty()
                ? ""
                : " WHERE " + String.join(" AND ", conditions);

        String sql = """
                SELECT COUNT(*),
                       COUNT(DISTINCT metadata ->> 'pdl'),
                       COALESCE(SUM(CAST(substring(content FROM '%s') AS bigint)), 0)
                FROM %s%s
                """.formatted(CONSOMMATION_REGEX, qualifiedTable, where);

        return new SqlQuery(sql.strip(), List.copyOf(parameters));
    }

    private static void addCondition(
            List<String> conditions,
            List<Object> parameters,
            String condition,
            String value
    ) {
        if (value != null) {
            conditions.add(condition);
            parameters.add(value);
        }
    }

    private static String asText(Integer value) {
        return value == null ? null : String.valueOf(value);
    }
}