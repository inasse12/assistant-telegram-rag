package com.example.releves.indexation.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Repository
public class VectorStoreRepository {

    private final JdbcTemplate jdbcTemplate;

    public VectorStoreRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Set<String> findExistingIds(List<String> ids) {

        if (ids.isEmpty()) {
            return Set.of();
        }

        List<UUID> uuids = ids.stream()
                .map(UUID::fromString)
                .toList();

        String placeholders = String.join(
                ", ",
                Collections.nCopies(uuids.size(), "?")
        );

        String sql = """
                SELECT id
                FROM public.vector_store
                WHERE id IN (%s)
                """.formatted(placeholders);

        return new HashSet<>(
                jdbcTemplate.query(
                        sql,
                        (rs, rowNum) -> rs.getString("id"),
                        uuids.toArray()
                )
        );
    }

    public long getTableSize() {

        Long size = jdbcTemplate.queryForObject(
                """
                SELECT pg_total_relation_size(
                    'public.vector_store'::regclass
                )
                """,
                Long.class
        );

        return size != null ? size : 0L;
    }

    public long countDocuments() {

        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.vector_store",
                Long.class
        );

        return count != null ? count : 0L;
    }
}