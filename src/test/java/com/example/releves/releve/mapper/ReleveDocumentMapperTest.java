package com.example.releves.releve.mapper;

import com.example.releves.releve.model.Anomalie;
import com.example.releves.releve.model.OptionTarifaire;
import com.example.releves.releve.model.Releve;
import com.example.releves.releve.model.Segment;
import com.example.releves.releve.model.TypeCompteur;
import com.example.releves.releve.model.TypeReleve;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReleveDocumentMapperTest {

    private ReleveDocumentMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new ReleveDocumentMapper();
    }

    @Test
    void genereUnTexteFrancaisAvecLesInformationsDuReleve() {
        Document document = mapper.toDocument(releveHphc("Relevé effectué automatiquement."));

        assertThat(document.getText())
                .contains("01016455098396")
                .contains("Marseille")
                .contains("23/01/2026")
                .contains("9 kVA")
                .contains("16688 kWh")
                .contains("14816 kWh")
                .contains("711 kWh")
                .contains("AUCUNE")
                .contains("Relevé effectué automatiquement.");
    }

    @Test
    void ecritLIndexDeBaseQuandLeReleveEstEnOptionBase() {
        Document document = mapper.toDocument(releveBase());

        assertThat(document.getText())
                .contains("L'index de base est de 1000 kWh.")
                .doesNotContain("heures pleines")
                .doesNotContain("heures creuses");
    }

    @Test
    void genereLesMetadonneesDeFiltrage() {
        Document document = mapper.toDocument(releveHphc("RAS."));

        assertThat(document.getMetadata())
                .containsEntry("id_releve", "REL-0000001")
                .containsEntry("pdl", "01016455098396")
                .containsEntry("annee", 2026)
                .containsEntry("mois", 1)
                .containsEntry("commune", "Marseille")
                .containsEntry("anomalie", "AUCUNE");
    }

    @Test
    void deriveLIdentifiantDuDocumentDeL_identifiantDuReleve() {
        UUID attendu = UUID.nameUUIDFromBytes(
                "releve:REL-0000001".getBytes(StandardCharsets.UTF_8));

        Document document = mapper.toDocument(releveHphc("RAS."));

        assertThat(document.getId()).isEqualTo(attendu.toString());
    }

    @Test
    void genereLeMemeIdentifiantPourLeMemeReleve() {
        Document premier = mapper.toDocument(releveHphc("RAS."));
        Document second = mapper.toDocument(releveHphc("RAS."));

        assertThat(premier.getId()).isEqualTo(second.getId());
    }

    @Test
    void genereDesIdentifiantsDifferentsPourDesRelevesDifferents() {
        Document premier = mapper.toDocument(releveHphc("RAS."));
        Document second = mapper.toDocument(releveBaseAvecId("REL-0000002"));

        assertThat(premier.getId()).isNotEqualTo(second.getId());
    }

    @Test
    void neDoublePasLePointQuandLeCommentaireSeTermineDejaParUnPoint() {
        Document document = mapper.toDocument(releveHphc("Compteur remplacé."));

        assertThat(document.getText())
                .contains("Commentaire : Compteur remplacé.")
                .doesNotContain("..");
    }

    @Test
    void ajouteUnPointQuandLeCommentaireNEnContientPas() {
        Document document = mapper.toDocument(releveHphc("Compteur remplacé"));

        assertThat(document.getText()).endsWith("Commentaire : Compteur remplacé.");
    }

    @Test
    void retireLesEspacesAutourDuCommentaire() {
        Document document = mapper.toDocument(releveHphc("   Chien menaçant   "));

        assertThat(document.getText()).endsWith("Commentaire : Chien menaçant.");
    }

    @Test
    void n_ecritPasDeCommentaireQuandIlEstVideOuComposeDEspaces() {
        assertThat(mapper.toDocument(releveHphc("")).getText())
                .doesNotContain("Commentaire");
        assertThat(mapper.toDocument(releveHphc("   ")).getText())
                .doesNotContain("Commentaire");
    }

    @Test
    void refuseUnReleveNull() {
        assertThatThrownBy(() -> mapper.toDocument(null))
                .isInstanceOf(NullPointerException.class);
    }

    private static Releve releveHphc(String commentaire) {
        return new Releve(
                "REL-0000001", "01016455098396", "222478686885",
                TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                "13000", 9, OptionTarifaire.HPHC, LocalDate.of(2026, 1, 23),
                TypeReleve.TELERELEVE, null, 16688, 14816, 711,
                Anomalie.AUCUNE, commentaire);
    }

    private static Releve releveBase() {
        return releveBaseAvecId("REL-0000003");
    }

    private static Releve releveBaseAvecId(String id) {
        return new Releve(
                id, "01155198222454", "171625363318",
                TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Nîmes",
                "30000", 6, OptionTarifaire.BASE, LocalDate.of(2024, 11, 1),
                TypeReleve.TELERELEVE, 1_000, null, null, 199,
                Anomalie.AUCUNE, "");
    }
}