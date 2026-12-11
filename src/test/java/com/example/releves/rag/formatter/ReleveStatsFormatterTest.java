package com.example.releves.rag.formatter;

import com.example.releves.rag.model.AggregationType;
import com.example.releves.rag.model.ReleveFilter;
import com.example.releves.rag.model.ReleveStats;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReleveStatsFormatterTest {

    private final ReleveStatsFormatter formatter = new ReleveStatsFormatter();

    private static ReleveFilter filtre(
            String pdl, Integer annee, Integer mois, String commune, String anomalie) {
        return new ReleveFilter(null, pdl, annee, mois, commune, anomalie);
    }

    @Test
    void formateLeTotalDUneCommuneSurUneAnnee() {
        String reponse = formatter.format(
                AggregationType.TOTAL,
                filtre(null, 2025, null, "Lyon", null),
                new ReleveStats(1800, 150, 1_381_288));

        assertThat(reponse).isEqualTo(
                "La consommation totale des relevés à Lyon en 2025 "
                        + "est de 1 381 288 kWh (1 800 relevés, 150 PDL).");
    }

    @Test
    void formateLeTotalDUnPdlSansRepeterLeNombreDePdl() {
        String reponse = formatter.format(
                AggregationType.TOTAL,
                filtre("01016455098396", 2025, null, null, null),
                new ReleveStats(12, 1, 8000));

        assertThat(reponse).isEqualTo(
                "La consommation totale du PDL 01016455098396 en 2025 "
                        + "est de 8 000 kWh (12 relevés).");
    }

    @Test
    void formateLaMoyenneAvecUneDecimale() {
        String reponse = formatter.format(
                AggregationType.MOYENNE,
                filtre(null, 2025, null, "Lyon", null),
                new ReleveStats(1800, 150, 1_381_288));

        assertThat(reponse).isEqualTo(
                "La consommation moyenne par relevé à Lyon en 2025 "
                        + "est de 767,4 kWh (sur 1 800 relevés).");
    }

    @Test
    void formateLaMoyenneDUnPdl() {
        String reponse = formatter.format(
                AggregationType.MOYENNE,
                filtre("01016455098396", null, null, null, null),
                new ReleveStats(25, 1, 10_000));

        assertThat(reponse).isEqualTo(
                "La consommation moyenne par relevé du PDL 01016455098396 "
                        + "est de 400,0 kWh (sur 25 relevés).");
    }

    @Test
    void formateUnComptageAvecUneAnomalie() {
        String reponse = formatter.format(
                AggregationType.NOMBRE,
                filtre(null, null, null, null, "SURCONSOMMATION"),
                new ReleveStats(1009, 980, 500_000));

        assertThat(reponse).isEqualTo(
                "Il y a 1 009 relevés avec l'anomalie « surconsommation » "
                        + "(980 PDL concernés).");
    }

    @Test
    void formateUnComptageAuSingulier() {
        String reponse = formatter.format(
                AggregationType.NOMBRE,
                filtre("01016455098396", 2025, 3, null, null),
                new ReleveStats(1, 1, 711));

        assertThat(reponse).isEqualTo(
                "Il y a 1 relevé pour le PDL 01016455098396 en mars 2025.");
    }

    @Test
    void accordeLeSingulierDuNombreDePdlConcernes() {
        String reponse = formatter.format(
                AggregationType.NOMBRE,
                filtre(null, null, null, "Brest", "SUSPICION_FRAUDE"),
                new ReleveStats(3, 1, 900));

        assertThat(reponse).isEqualTo(
                "Il y a 3 relevés à Brest avec l'anomalie « suspicion de fraude » "
                        + "(1 PDL concerné).");
    }

    @Test
    void nommeLeMoisSeulSansAnnee() {
        String reponse = formatter.format(
                AggregationType.NOMBRE,
                filtre("01016455098396", null, 2, null, null),
                new ReleveStats(2, 1, 100));

        assertThat(reponse).contains("en février");
    }

    @Test
    void ecritLeCodeBrutQuandLAnomalieEstInconnue() {
        String reponse = formatter.format(
                AggregationType.NOMBRE,
                filtre("01016455098396", null, null, null, "NOUVELLE_ANOMALIE"),
                new ReleveStats(2, 1, 100));

        assertThat(reponse).contains("« nouvelle_anomalie »");
    }

    @Test
    void repondQuAucunReleveNeCorrespondQuandLeResultatEstVide() {
        String reponse = formatter.format(
                AggregationType.TOTAL,
                filtre(null, 2030, null, "Lyon", null),
                new ReleveStats(0, 0, 0));

        assertThat(reponse).isEqualTo(ReleveStatsFormatter.AUCUN_RELEVE);
    }
}