package com.example.releves.rag.repository;

import com.example.releves.rag.model.ReleveFilter;
import com.example.releves.rag.model.ReleveStats;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReleveStatsRepositoryTest {

    private static final ReleveFilter FILTRE_LYON =
            new ReleveFilter(null, null, 2025, null, "Lyon", null);

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Test
    void interrogueLaTableAvecLeSchemaEtLeNomConfigures() {
        ReleveStats attendu = new ReleveStats(1800, 150, 1_381_288);
        when(jdbcTemplate.queryForObject(
                contains("FROM mon_schema.ma_table"),
                ArgumentMatchers.<RowMapper<ReleveStats>>any(),
                any(Object[].class)))
                .thenReturn(attendu);

        ReleveStatsRepository repository =
                new ReleveStatsRepository(jdbcTemplate, "mon_schema", "ma_table");

        assertThat(repository.compute(FILTRE_LYON)).isEqualTo(attendu);
    }

    @Test
    void renvoieDesZerosQuandLaBaseNeRepondRien() {
        when(jdbcTemplate.queryForObject(
                ArgumentMatchers.anyString(),
                ArgumentMatchers.<RowMapper<ReleveStats>>any(),
                any(Object[].class)))
                .thenReturn(null);

        ReleveStatsRepository repository =
                new ReleveStatsRepository(jdbcTemplate, "public", "vector_store");

        assertThat(repository.compute(FILTRE_LYON))
                .isEqualTo(new ReleveStats(0, 0, 0));
    }

    @Test
    void transformeLaLigneSqlEnStatistiques() throws SQLException {
        ReleveStatsRepository repository =
                new ReleveStatsRepository(jdbcTemplate, "public", "vector_store");
        repository.compute(FILTRE_LYON);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<RowMapper<ReleveStats>> mapper =
                ArgumentCaptor.forClass(RowMapper.class);
        verify(jdbcTemplate).queryForObject(
                ArgumentMatchers.anyString(), mapper.capture(), any(Object[].class));

        ResultSet rs = mock(ResultSet.class);
        when(rs.getLong(1)).thenReturn(1800L);
        when(rs.getLong(2)).thenReturn(150L);
        when(rs.getLong(3)).thenReturn(1_381_288L);

        assertThat(mapper.getValue().mapRow(rs, 0))
                .isEqualTo(new ReleveStats(1800, 150, 1_381_288));
    }

    @Test
    void refuseUnNomDeTableQuiNEstPasUnIdentifiantSql() {
        assertThatThrownBy(() ->
                new ReleveStatsRepository(jdbcTemplate, "public", "vector_store; DROP TABLE x"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Identifiant SQL invalide");
    }

    @Test
    void refuseUnSchemaNull() {
        assertThatThrownBy(() ->
                new ReleveStatsRepository(jdbcTemplate, null, "vector_store"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}