package com.example.releves.rag.filter;

import com.example.releves.rag.model.ReleveFilter;
import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;

import static org.assertj.core.api.Assertions.assertThat;

class ReleveFilterBuilderTest {

    private final ReleveFilterBuilder filterBuilder = new ReleveFilterBuilder();

    @Test
    void renvoieNullQuandLeFiltreNeContientAucunCritere() {
        ReleveFilter vide = new ReleveFilter(null, null, null, null, null, null);

        assertThat(filterBuilder.build(vide)).isNull();
    }

    @Test
    void construitUneEgaliteSurLePdlSeul() {
        ReleveFilter filtre =
                new ReleveFilter(null, "01016455098396", null, null, null, null);

        Filter.Expression attendu =
                new FilterExpressionBuilder().eq("pdl", "01016455098396").build();

        assertThat(filterBuilder.build(filtre)).isEqualTo(attendu);
    }

    @Test
    void construitUneEgaliteSurLAnneeSeule() {
        ReleveFilter filtre = new ReleveFilter(null, null, 2026, null, null, null);

        assertThat(filterBuilder.build(filtre))
                .isEqualTo(new FilterExpressionBuilder().eq("annee", 2026).build());
    }

    @Test
    void combineLePdlLAnneeEtLeMoisParDesEt() {
        ReleveFilter filtre =
                new ReleveFilter(null, "01016455098396", 2026, 1, null, null);

        FilterExpressionBuilder b = new FilterExpressionBuilder();
        Filter.Expression attendu = b.and(
                b.and(b.eq("pdl", "01016455098396"), b.eq("annee", 2026)),
                b.eq("mois", 1)).build();

        assertThat(filterBuilder.build(filtre)).isEqualTo(attendu);
    }

    @Test
    void combineTousLesCriteresDansLOrdreIdentifiantPdlAnneeMoisCommuneAnomalie() {
        ReleveFilter filtre = new ReleveFilter(
                "REL-0000001", "01016455098396", 2026, 1, "Marseille", "AUCUNE");

        FilterExpressionBuilder b = new FilterExpressionBuilder();
        Filter.Expression attendu = b.and(
                b.and(
                        b.and(
                                b.and(
                                        b.and(b.eq("id_releve", "REL-0000001"),
                                                b.eq("pdl", "01016455098396")),
                                        b.eq("annee", 2026)),
                                b.eq("mois", 1)),
                        b.eq("commune", "Marseille")),
                b.eq("anomalie", "AUCUNE")).build();

        assertThat(filterBuilder.build(filtre)).isEqualTo(attendu);
    }

    @Test
    void ignoreLesCriteresAbsentsDansLaCombinaison() {
        ReleveFilter filtre =
                new ReleveFilter(null, null, null, null, "Lyon", "SURCONSOMMATION");

        FilterExpressionBuilder b = new FilterExpressionBuilder();
        Filter.Expression attendu =
                b.and(b.eq("commune", "Lyon"), b.eq("anomalie", "SURCONSOMMATION"))
                        .build();

        assertThat(filterBuilder.build(filtre)).isEqualTo(attendu);
    }
}