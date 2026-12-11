package com.example.releves.rag.catalog;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class VectorStoreCommuneCatalog
        implements CommuneCatalog {

    private static final Pattern SQL_IDENTIFIER =
            Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    private final JdbcTemplate jdbcTemplate;

    private final String qualifiedTable;

    private volatile Set<String> cache;

    public VectorStoreCommuneCatalog(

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

    @Override
    public Set<String> communes() {

        Set<String> local = cache;

        if (local != null) {
            return local;
        }

        synchronized (this) {

            local = cache;

            if (local == null) {

                local = loadCommunes();

                if (!local.isEmpty()) {
                    cache = local;
                }
            }

            return local;
        }
    }

    private Set<String> loadCommunes() {

        String sql = """
                SELECT DISTINCT metadata ->> 'commune'
                FROM %s
                WHERE metadata ->> 'commune' IS NOT NULL
                  AND TRIM(metadata ->> 'commune') <> ''
                """.formatted(qualifiedTable);

        List<String> communes =
                jdbcTemplate.queryForList(
                        sql,
                        String.class
                );

        return Set.copyOf(communes);
    }

    public synchronized void invalidateCache() {
        cache = null;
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