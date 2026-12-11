package com.example.releves.rag.repository;

import com.example.releves.rag.model.ReleveFilter;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReleveStatsQueryTest {

    private static final String TABLE = "public.vector_store";

    @Test
    void neMetAucunWhereSansFiltre() {
        ReleveFilter filtre = new ReleveFilter(null, null, null, null, null, null);

        ReleveStatsQuery.SqlQuery requete = ReleveStatsQuery.build(TABLE, filtre);

        assertThat(requete.sql())
                .contains("FROM public.vector_store")
                .doesNotContain("WHERE");
        assertThat(requete.parameters()).isEmpty();
    }

    @Test
    void ajouteUneConditionParFiltreDansLOrdreAttendu() {
        ReleveFilter filtre = new ReleveFilter(
                "REL-0000001", "01016455098396", 2025, 3, "Lyon", "SURCONSOMMATION");

        ReleveStatsQuery.SqlQuery requete = ReleveStatsQuery.build(TABLE, filtre);

        assertThat(requete.sql()).contains(
                "WHERE metadata ->> 'id_releve' = ? "
                        + "AND metadata ->> 'pdl' = ? "
                        + "AND metadata ->> 'annee' = ? "
                        + "AND metadata ->> 'mois' = ? "
                        + "AND metadata ->> 'commune' = ? "
                        + "AND metadata ->> 'anomalie' = ?");
        assertThat(requete.parameters()).containsExactly(
                "REL-0000001", "01016455098396", "2025", "3", "Lyon", "SURCONSOMMATION");
    }

    @Test
    void neConcateneJamaisUneValeurDansLeSql() {
        String hostile = "Lyon' OR '1'='1";
        ReleveFilter filtre = new ReleveFilter(null, null, null, null, hostile, null);

        ReleveStatsQuery.SqlQuery requete = ReleveStatsQuery.build(TABLE, filtre);

        assertThat(requete.sql()).doesNotContain("OR '1'='1");
        assertThat(requete.parameters()).containsExactly(hostile);
    }

    @Test
    void extraitLaConsommationDuTexteDuDocument() {
        ReleveFilter filtre = new ReleveFilter(null, null, null, null, null, null);

        String sql = ReleveStatsQuery.build(TABLE, filtre).sql();

        assertThat(sql)
                .contains("substring(content FROM 'précédent est de ([0-9]+) kWh')")
                .contains("COUNT(DISTINCT metadata ->> 'pdl')");
    }

    @Test
    void laListeDeParametresEstImmuable() {
        ReleveFilter filtre = new ReleveFilter(null, "01016455098396", null, null, null, null);

        ReleveStatsQuery.SqlQuery requete = ReleveStatsQuery.build(TABLE, filtre);

        assertThatThrownBy(() -> requete.parameters().add("x"))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}