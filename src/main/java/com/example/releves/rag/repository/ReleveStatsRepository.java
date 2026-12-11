package com.example.releves.rag.repository;

import com.example.releves.rag.model.ReleveFilter;
import com.example.releves.rag.model.ReleveStats;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.regex.Pattern;

@Repository
public class ReleveStatsRepository {

    private static final Pattern SQL_IDENTIFIER =
            Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    private final JdbcTemplate jdbcTemplate;

    private final String qualifiedTable;

    public ReleveStatsRepository(

            JdbcTemplate jdbcTemplate,

            @Value("${spring.ai.vectorstore.pgvector.schema-name:public}")
            String schema,

            @Value("${spring.ai.vectorstore.pgvector.table-name:vector_store}")
            String table
    ) {

        this.jdbcTemplate = jdbcTemplate;

        this.qualifiedTable =
                requireIdentifier(schema)
                        + "."
                        + requireIdentifier(table);
    }

    public ReleveStats compute(ReleveFilter filter) {

        ReleveStatsQuery.SqlQuery query =
                ReleveStatsQuery.build(qualifiedTable, filter);

        ReleveStats stats = jdbcTemplate.queryForObject(
                query.sql(),
                (rs, rowNum) -> new ReleveStats(
                        rs.getLong(1),
                        rs.getLong(2),
                        rs.getLong(3)
                ),
                query.parameters().toArray()
        );

        return stats == null ? new ReleveStats(0, 0, 0) : stats;
    }

    private static String requireIdentifier(String name) {

        if (name == null
                || !SQL_IDENTIFIER.matcher(name).matches()) {

            throw new IllegalArgumentException(
                    "Identifiant SQL invalide : " + name
            );
        }

        return name;
    }
}