package com.example.releves.rag.catalog;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VectorStoreCommuneCatalogTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    private VectorStoreCommuneCatalog catalogue() {
        return new VectorStoreCommuneCatalog(jdbcTemplate, "public", "vector_store");
    }

    @Test
    void renvoieLesCommunesDistinctesLuesDansLaBase() {
        when(jdbcTemplate.queryForList(anyString(), eq(String.class)))
                .thenReturn(List.of("Nîmes", "Brest"));

        assertThat(catalogue().communes()).containsExactlyInAnyOrder("Nîmes", "Brest");
    }

    @Test
    void interrogeLaTableDuVectorStoreAvecLeSchemaEtLeNomConfigures() {
        when(jdbcTemplate.queryForList(anyString(), eq(String.class)))
                .thenReturn(List.of("Lyon"));
        VectorStoreCommuneCatalog catalogue =
                new VectorStoreCommuneCatalog(jdbcTemplate, "mon_schema", "ma_table");

        catalogue.communes();

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).queryForList(sql.capture(), eq(String.class));
        assertThat(sql.getValue())
                .contains("FROM mon_schema.ma_table")
                .contains("metadata ->> 'commune'");
    }

    @Test
    void conserveLesCommunesEnMemoireApresLaPremiereLecture() {
        when(jdbcTemplate.queryForList(anyString(), eq(String.class)))
                .thenReturn(List.of("Lyon"));
        VectorStoreCommuneCatalog catalogue = catalogue();

        Set<String> premier = catalogue.communes();
        Set<String> second = catalogue.communes();

        assertThat(second).isSameAs(premier);
        verify(jdbcTemplate, times(1)).queryForList(anyString(), eq(String.class));
    }

    @Test
    void neMemorisePasUnResultatVideCarLaBasePeutEtreIndexeePlusTard() {
        when(jdbcTemplate.queryForList(anyString(), eq(String.class)))
                .thenReturn(List.of());
        VectorStoreCommuneCatalog catalogue = catalogue();

        assertThat(catalogue.communes()).isEmpty();
        assertThat(catalogue.communes()).isEmpty();

        verify(jdbcTemplate, times(2)).queryForList(anyString(), eq(String.class));
    }

    @Test
    void relitLaBaseApresInvalidationDuCache() {
        when(jdbcTemplate.queryForList(anyString(), eq(String.class)))
                .thenReturn(List.of("Lyon"))
                .thenReturn(List.of("Lyon", "Brest"));
        VectorStoreCommuneCatalog catalogue = catalogue();

        assertThat(catalogue.communes()).containsExactly("Lyon");
        catalogue.invalidateCache();

        assertThat(catalogue.communes()).containsExactlyInAnyOrder("Lyon", "Brest");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"vector-store", "a b", "1table", "public; DROP TABLE x"})
    void refuseUnNomDeTableQuiNEstPasUnIdentifiantSqlSur(String table) {
        assertThatThrownBy(
                () -> new VectorStoreCommuneCatalog(jdbcTemplate, "public", table))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Identifiant SQL invalide");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"mon-schema", "x.y", "public; DROP TABLE x"})
    void refuseUnNomDeSchemaQuiNEstPasUnIdentifiantSqlSur(String schema) {
        assertThatThrownBy(
                () -> new VectorStoreCommuneCatalog(jdbcTemplate, schema, "vector_store"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Identifiant SQL invalide");
    }
}