package com.example.releves.releve.reader;

import com.example.releves.releve.model.OptionTarifaire;
import com.example.releves.releve.model.Releve;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.fail;

class ReleveCsvReaderTest {

    private static final String EN_TETE =
            "id_releve;pdl;numero_compteur;type_compteur;segment;commune;"
                    + "code_postal;puissance_souscrite_kva;option_tarifaire;"
                    + "date_releve;type_releve;index_base_kwh;index_hp_kwh;"
                    + "index_hc_kwh;consommation_kwh;anomalie;commentaire";

    private static final String LIGNE_BASE =
            "REL-0000001;01016455098396;222478686885;LINKY_MONOPHASE;"
                    + "RESIDENTIEL;Marseille;13000;9;BASE;2026-01-23;"
                    + "TELERELEVE;1000;;;711;AUCUNE;";

    private static final String LIGNE_HPHC =
            "REL-0000002;01250525979745;161841160866;LINKY_MONOPHASE;"
                    + "RESIDENTIEL;Perpignan;66000;12;HPHC;2024-11-01;"
                    + "TELERELEVE;;16688;14816;986;AUCUNE;";

    @TempDir
    Path tempDir;

    private ReleveCsvReader reader;

    @BeforeEach
    void initialiser() {
        reader = new ReleveCsvReader(new ReleveCsvLineParser(), new ReleveValidator());
    }

    @Test
    void lisUnReleveBaseEnConservantLesZerosDeTete() throws IOException {
        Path fichier = csv(LIGNE_BASE);
        List<Releve> releves = new ArrayList<>();

        ReleveCsvReader.ReadSummary bilan = reader.read(
                fichier, releves::add,
                rejet -> fail("Aucune ligne ne devrait être rejetée"), 0);

        assertThat(bilan.readCount()).isEqualTo(1);
        assertThat(bilan.rejectedCount()).isZero();
        assertThat(releves).hasSize(1);
        assertThat(releves.getFirst().pdl()).isEqualTo("01016455098396");
        assertThat(releves.getFirst().indexBaseKwh()).isEqualTo(1_000);
    }

    @Test
    void lisUnReleveHphcEnConservantLesChampsVides() throws IOException {
        List<Releve> releves = new ArrayList<>();

        reader.read(csv(LIGNE_HPHC), releves::add,
                rejet -> fail("Aucune ligne ne devrait être rejetée"), 0);

        Releve releve = releves.getFirst();
        assertThat(releve.optionTarifaire()).isEqualTo(OptionTarifaire.HPHC);
        assertThat(releve.indexBaseKwh()).isNull();
        assertThat(releve.indexHpKwh()).isEqualTo(16_688);
        assertThat(releve.indexHcKwh()).isEqualTo(14_816);
    }

    @Test
    void conserveLesAccentsEtLesCommentaires() throws IOException {
        String ligne = LIGNE_BASE.replace("Marseille", "Nîmes")
                + "Index communiqué par le client.";
        List<Releve> releves = new ArrayList<>();

        reader.read(csv(ligne), releves::add,
                rejet -> fail("Aucune ligne ne devrait être rejetée"), 0);

        assertThat(releves.getFirst().commune()).isEqualTo("Nîmes");
        assertThat(releves.getFirst().commentaire())
                .isEqualTo("Index communiqué par le client.");
    }

    @Test
    void rejetteUneLigneInvalideAvecSonNumeroEtContinueLaLecture()
            throws IOException {
        String invalide = LIGNE_HPHC.replace("LINKY_MONOPHASE", "TYPE_INVALIDE");
        Path fichier = csv(LIGNE_BASE, invalide,
                LIGNE_BASE.replace("REL-0000001", "REL-0000003"));
        List<Releve> releves = new ArrayList<>();
        List<ReleveCsvReader.RejectedLine> rejets = new ArrayList<>();

        ReleveCsvReader.ReadSummary bilan =
                reader.read(fichier, releves::add, rejets::add, 0);

        assertThat(bilan.readCount()).isEqualTo(2);
        assertThat(bilan.rejectedCount()).isEqualTo(1);
        assertThat(releves).extracting(Releve::idReleve)
                .containsExactly("REL-0000001", "REL-0000003");
        assertThat(rejets).hasSize(1);
        assertThat(rejets.getFirst().lineNumber()).isEqualTo(3);
        assertThat(rejets.getFirst().reason()).contains("TYPE_INVALIDE");
    }

    @Test
    void rejetteUneLigneAvecUnMauvaisNombreDeColonnes() throws IOException {
        List<ReleveCsvReader.RejectedLine> rejets = new ArrayList<>();

        ReleveCsvReader.ReadSummary bilan = reader.read(
                csv("REL-0000001;01016455098396;222478686885"),
                releve -> fail("Le relevé ne devrait pas être accepté"),
                rejets::add, 0);

        assertThat(bilan.readCount()).isZero();
        assertThat(bilan.rejectedCount()).isEqualTo(1);
        assertThat(rejets.getFirst().lineNumber()).isEqualTo(2);
        assertThat(rejets.getFirst().reason()).contains("Nombre de colonnes incorrect");
    }

    @Test
    void rejetteUnReleveDontLesIndexSontIncoherentsAvecL_optionTarifaire()
            throws IOException {
        String incoherent = LIGNE_BASE.replace(";1000;;;711;", ";1000;50;;711;");
        List<ReleveCsvReader.RejectedLine> rejets = new ArrayList<>();

        ReleveCsvReader.ReadSummary bilan = reader.read(
                csv(incoherent), releve -> fail("Relevé incohérent accepté"),
                rejets::add, 0);

        assertThat(bilan.rejectedCount()).isEqualTo(1);
        assertThat(rejets.getFirst().reason()).contains("index_hp_kwh");
    }

    @Test
    void s_arreteApresLaLimiteDeRelevesValides() throws IOException {
        Path fichier = csv(LIGNE_BASE, LIGNE_HPHC, LIGNE_BASE, LIGNE_HPHC, LIGNE_BASE);
        List<Releve> releves = new ArrayList<>();

        ReleveCsvReader.ReadSummary bilan =
                reader.read(fichier, releves::add, rejet -> { }, 2);

        assertThat(bilan.readCount()).isEqualTo(2);
        assertThat(releves).hasSize(2);
    }

    @Test
    void neCompteLesLignesRejeteesDansLaLimite() throws IOException {
        String invalide = LIGNE_HPHC.replace("LINKY_MONOPHASE", "TYPE_INVALIDE");
        List<Releve> releves = new ArrayList<>();

        ReleveCsvReader.ReadSummary bilan = reader.read(
                csv(invalide, LIGNE_BASE, LIGNE_HPHC), releves::add, rejet -> { }, 1);

        assertThat(bilan.readCount()).isEqualTo(1);
        assertThat(bilan.rejectedCount()).isEqualTo(1);
    }

    @Test
    void lisToutLeFichierQuandLaLimiteVautZero() throws IOException {
        ReleveCsvReader.ReadSummary bilan = reader.read(
                csv(LIGNE_BASE, LIGNE_HPHC, LIGNE_BASE),
                releve -> { }, rejet -> { }, 0);

        assertThat(bilan.readCount()).isEqualTo(3);
    }

    @Test
    void refuseUneLimiteNegative() throws IOException {
        Path fichier = csv(LIGNE_BASE);

        assertThatThrownBy(() -> reader.read(fichier, r -> { }, r -> { }, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("limite");
    }

    @Test
    void refuseUnCheminOuDesTraitementsAbsents() throws IOException {
        Path fichier = csv(LIGNE_BASE);

        assertThatThrownBy(() -> reader.read(null, r -> { }, r -> { }, 0))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("chemin");
        assertThatThrownBy(() -> reader.read(fichier, null, r -> { }, 0))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("releveHandler");
        assertThatThrownBy(() -> reader.read(fichier, r -> { }, null, 0))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("rejectionHandler");
    }

    @Test
    void arreteLaLectureQuandL_enTeteEstIncorrect() throws IOException {
        Path fichier = tempDir.resolve("mauvais.csv");
        Files.writeString(fichier, "colonne_a;colonne_b\n" + LIGNE_BASE);

        assertThatThrownBy(() -> reader.read(fichier, r -> { }, r -> { }, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Nombre de colonnes incorrect");
    }

    @Test
    void arreteLaLectureQuandLeFichierEstVide() throws IOException {
        Path fichier = tempDir.resolve("vide.csv");
        Files.writeString(fichier, "");

        assertThatThrownBy(() -> reader.read(fichier, r -> { }, r -> { }, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("vide");
    }

    @Test
    void signaleUnFichierIntrouvable() {
        Path absent = tempDir.resolve("absent.csv");

        assertThatThrownBy(() -> reader.read(absent, r -> { }, r -> { }, 0))
                .isInstanceOf(NoSuchFileException.class);
    }

    @Test
    void compteLesLignesDeDonneesSansCompterL_enTete() throws IOException {
        assertThat(reader.countDataLines(csv(LIGNE_BASE, LIGNE_HPHC, LIGNE_BASE)))
                .isEqualTo(3);
    }

    @Test
    void compteZeroLigneQuandLeFichierNeContientQueL_enTete() throws IOException {
        Path fichier = tempDir.resolve("seul-en-tete.csv");
        Files.writeString(fichier, EN_TETE + "\n");

        assertThat(reader.countDataLines(fichier)).isZero();
    }

    @Test
    void refuseDeCompterLesLignesDUnFichierVide() throws IOException {
        Path fichier = tempDir.resolve("vide.csv");
        Files.writeString(fichier, "");

        assertThatThrownBy(() -> reader.countDataLines(fichier))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("vide");
    }

    @Test
    void refuseDeCompterLesLignesQuandL_enTeteEstIncorrect() throws IOException {
        Path fichier = tempDir.resolve("mauvais.csv");
        Files.writeString(fichier, "a;b\n" + LIGNE_BASE);

        assertThatThrownBy(() -> reader.countDataLines(fichier))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refuseDeCompterLesLignesSansChemin() {
        assertThatThrownBy(() -> reader.countDataLines(null))
                .isInstanceOf(NullPointerException.class);
    }

    private Path csv(String... lignes) throws IOException {
        Path fichier = tempDir.resolve("releves.csv");
        Files.writeString(fichier, EN_TETE + "\n" + String.join("\n", lignes));
        return fichier;
    }
}