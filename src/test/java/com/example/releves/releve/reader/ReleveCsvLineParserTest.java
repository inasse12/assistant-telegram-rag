package com.example.releves.releve.reader;

import com.example.releves.releve.model.Anomalie;
import com.example.releves.releve.model.OptionTarifaire;
import com.example.releves.releve.model.Releve;
import com.example.releves.releve.model.Segment;
import com.example.releves.releve.model.TypeCompteur;
import com.example.releves.releve.model.TypeReleve;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReleveCsvLineParserTest {

    private static final String EN_TETE =
            "id_releve;pdl;numero_compteur;type_compteur;segment;commune;"
                    + "code_postal;puissance_souscrite_kva;option_tarifaire;"
                    + "date_releve;type_releve;index_base_kwh;index_hp_kwh;"
                    + "index_hc_kwh;consommation_kwh;anomalie;commentaire";

    private static final String LIGNE_BASE =
            "REL-0000001;01016455098396;222478686885;LINKY_MONOPHASE;"
                    + "RESIDENTIEL;Marseille;13000;9;BASE;2026-01-23;"
                    + "TELERELEVE;1000;;;711;AUCUNE;";

    private final ReleveCsvLineParser parser = new ReleveCsvLineParser();

    static Stream<Arguments> valeursInvalides() {
        return Stream.of(
                Arguments.of(0, " ", "id_releve"),
                Arguments.of(1, "", "pdl"),
                Arguments.of(2, "", "numero_compteur"),
                Arguments.of(3, "TRIPHASE", "type_compteur"),
                Arguments.of(4, "AUTRE", "segment"),
                Arguments.of(5, "", "commune"),
                Arguments.of(6, "", "code_postal"),
                Arguments.of(7, "neuf", "puissance_souscrite_kva"),
                Arguments.of(7, "", "puissance_souscrite_kva"),
                Arguments.of(8, "TARIF", "option_tarifaire"),
                Arguments.of(9, "23/01/2026", "date_releve"),
                Arguments.of(9, "2026-13-45", "date_releve"),
                Arguments.of(9, "", "date_releve"),
                Arguments.of(10, "AUTRE", "type_releve"),
                Arguments.of(11, "abc", "index_base_kwh"),
                Arguments.of(12, "1.5", "index_hp_kwh"),
                Arguments.of(13, "x", "index_hc_kwh"),
                Arguments.of(14, "abc", "consommation_kwh"),
                Arguments.of(14, "", "consommation_kwh"),
                Arguments.of(15, "INCONNUE", "anomalie")
        );
    }

    @Test
    void accepteL_enTeteAttendu() {
        assertThatCode(() -> parser.validateHeader(EN_TETE))
                .doesNotThrowAnyException();
    }

    @Test
    void accepteL_enTeteQuiCommenceParUnBomUtf8() {
        assertThatCode(() -> parser.validateHeader("\uFEFF" + EN_TETE))
                .doesNotThrowAnyException();
    }

    @Test
    void refuseUnEnTeteAbsent() {
        assertThatThrownBy(() -> parser.validateHeader(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("vide");
    }

    @Test
    void refuseUnEnTeteAvecUnMauvaisNombreDeColonnes() {
        assertThatThrownBy(() -> parser.validateHeader("id_releve;pdl"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("2 au lieu de 17");
    }

    @Test
    void refuseUnEnTeteAvecUneColonneIncorrecteEtIndiqueSaPosition() {
        String enTete = EN_TETE.replace(";pdl;", ";identifiant_pdl;");

        assertThatThrownBy(() -> parser.validateHeader(enTete))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("colonne 2")
                .hasMessageContaining("identifiant_pdl");
    }

    @Test
    void lisUneLigneBaseEnConservantLesZerosDeTete() {
        Releve releve = parser.parseLine(LIGNE_BASE);

        assertThat(releve.idReleve()).isEqualTo("REL-0000001");
        assertThat(releve.pdl()).isEqualTo("01016455098396");
        assertThat(releve.numeroCompteur()).isEqualTo("222478686885");
        assertThat(releve.typeCompteur()).isEqualTo(TypeCompteur.LINKY_MONOPHASE);
        assertThat(releve.segment()).isEqualTo(Segment.RESIDENTIEL);
        assertThat(releve.commune()).isEqualTo("Marseille");
        assertThat(releve.puissanceSouscriteKva()).isEqualTo(9);
        assertThat(releve.optionTarifaire()).isEqualTo(OptionTarifaire.BASE);
        assertThat(releve.dateReleve()).isEqualTo(LocalDate.of(2026, 1, 23));
        assertThat(releve.typeReleve()).isEqualTo(TypeReleve.TELERELEVE);
        assertThat(releve.indexBaseKwh()).isEqualTo(1_000);
        assertThat(releve.indexHpKwh()).isNull();
        assertThat(releve.indexHcKwh()).isNull();
        assertThat(releve.consommationKwh()).isEqualTo(711);
        assertThat(releve.anomalie()).isEqualTo(Anomalie.AUCUNE);
        assertThat(releve.commentaire()).isEmpty();
    }

    @Test
    void conserveLeZeroDeTeteDUnCodePostal() {
        Releve releve = parser.parseLine(ligneAvec(6, "06000"));

        assertThat(releve.codePostal()).isEqualTo("06000");
    }

    @Test
    void lisUneLigneHphcEnLaissantVideLIndexDeBase() {
        String ligne = "REL-0000004;01250525979745;161841160866;LINKY_MONOPHASE;"
                + "RESIDENTIEL;Perpignan;66000;12;HPHC;2024-11-01;TELERELEVE;"
                + ";16688;14816;986;AUCUNE;";

        Releve releve = parser.parseLine(ligne);

        assertThat(releve.optionTarifaire()).isEqualTo(OptionTarifaire.HPHC);
        assertThat(releve.indexBaseKwh()).isNull();
        assertThat(releve.indexHpKwh()).isEqualTo(16_688);
        assertThat(releve.indexHcKwh()).isEqualTo(14_816);
    }

    @Test
    void conserveLesAccentsEtLeCommentaireEnRetirantLesEspacesAutour() {
        String ligne = ligneAvec(5, "Nîmes") + "  Index communiqué par le client.  ";

        Releve releve = parser.parseLine(ligne);

        assertThat(releve.commune()).isEqualTo("Nîmes");
        assertThat(releve.commentaire()).isEqualTo("Index communiqué par le client.");
    }

    @Test
    void retireLesEspacesAutourDesValeursObligatoires() {
        Releve releve = parser.parseLine(ligneAvec(1, "  01016455098396  "));

        assertThat(releve.pdl()).isEqualTo("01016455098396");
    }

    @Test
    void refuseUneLigneAvecUnMauvaisNombreDeColonnes() {
        assertThatThrownBy(() -> parser.parseLine("REL-0000001;01016455098396"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Nombre de colonnes incorrect")
                .hasMessageContaining("2 au lieu de 17");
    }

    @ParameterizedTest
    @MethodSource("valeursInvalides")
    void refuseUneValeurInvalideEtNommeLeChampEnCause(
            int colonne, String valeur, String champ) {
        assertThatThrownBy(() -> parser.parseLine(ligneAvec(colonne, valeur)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(champ);
    }

    @Test
    void listeLesValeursAutoriseesQuandUneEnumerationEstInvalide() {
        assertThatThrownBy(() -> parser.parseLine(ligneAvec(3, "TRIPHASE")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("LINKY_MONOPHASE")
                .hasMessageContaining("ELECTRONIQUE");
    }

    @Test
    void refuseUnePuissanceNulleViaLesReglesDuReleve() {
        assertThatThrownBy(() -> parser.parseLine(ligneAvec(7, "0")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("puissance");
    }

    @Test
    void refuseUneConsommationNegativeViaLesReglesDuReleve() {
        assertThatThrownBy(() -> parser.parseLine(ligneAvec(14, "-5")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("consommation");
    }

    private static String ligneAvec(int colonne, String valeur) {
        String[] colonnes = LIGNE_BASE.split(";", -1);
        colonnes[colonne] = valeur;
        return String.join(";", colonnes);
    }
}