package com.example.releves.indexation.repository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VectorStoreRepositoryTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    void interrogeLaBaseAvecUnPlaceholderParIdentifiantEtRenvoieLesIdentifiantsTrouves()
            throws Exception {
        UUID premier = UUID.nameUUIDFromBytes("releve:REL-0000001".getBytes());
        UUID second = UUID.nameUUIDFromBytes("releve:REL-0000002".getBytes());
        List<Object> sqlEtArguments = new ArrayList<>();

        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(Object[].class)))
                .thenAnswer(invocation -> {
                    sqlEtArguments.addAll(Arrays.asList(invocation.getArguments()));
                    RowMapper<String> mapper = invocation.getArgument(1);
                    ResultSet rs = org.mockito.Mockito.mock(ResultSet.class);
                    when(rs.getString("id")).thenReturn(premier.toString());
                    return List.of(mapper.mapRow(rs, 0));
                });
        VectorStoreRepository repository = new VectorStoreRepository(jdbcTemplate);

        Set<String> existants = repository.findExistingIds(
                List.of(premier.toString(), second.toString()));

        assertThat(existants).containsExactly(premier.toString());
        assertThat((String) sqlEtArguments.get(0)).contains("IN (?, ?)");
        assertThat(sqlEtArguments.subList(2, sqlEtArguments.size()))
                .containsExactly(premier, second);
    }

    @Test
    void neInterrogePasLaBaseQuandAucunIdentifiantNEstDemande() {
        VectorStoreRepository repository = new VectorStoreRepository(jdbcTemplate);

        assertThat(repository.findExistingIds(List.of())).isEmpty();

        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void refuseUnIdentifiantQuiNEstPasUnUuid() {
        VectorStoreRepository repository = new VectorStoreRepository(jdbcTemplate);

        assertThatThrownBy(() -> repository.findExistingIds(List.of("pas-un-uuid")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void renvoieLaTailleTotaleDeLaTable() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class)))
                .thenReturn(2_048L);

        assertThat(new VectorStoreRepository(jdbcTemplate).getTableSize())
                .isEqualTo(2_048L);
    }

    @Test
    void renvoieZeroQuandLaTailleDeLaTableEstNulle() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class)))
                .thenReturn(null);

        assertThat(new VectorStoreRepository(jdbcTemplate).getTableSize()).isZero();
    }

    @Test
    void compteLesDocumentsDeLaTable() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class)))
                .thenReturn(100_000L);

        assertThat(new VectorStoreRepository(jdbcTemplate).countDocuments())
                .isEqualTo(100_000L);
    }

    @Test
    void renvoieZeroQuandLeComptageDesDocumentsEstNull() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class)))
                .thenReturn(null);

        assertThat(new VectorStoreRepository(jdbcTemplate).countDocuments()).isZero();
    }
}