package com.example.releves.releve.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReleveTest {

    private static final LocalDate DATE = LocalDate.of(2026, 1, 23);

    static Stream<Executable> champsObligatoiresAbsents() {
        return Stream.of(
                () -> construire(null, "01016455098396", "222478686885",
                        TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                        "13000", OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                        Anomalie.AUCUNE),
                () -> construire("REL-1", null, "222478686885",
                        TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                        "13000", OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                        Anomalie.AUCUNE),
                () -> construire("REL-1", "01016455098396", null,
                        TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                        "13000", OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                        Anomalie.AUCUNE),
                () -> construire("REL-1", "01016455098396", "222478686885",
                        null, Segment.RESIDENTIEL, "Marseille",
                        "13000", OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                        Anomalie.AUCUNE),
                () -> construire("REL-1", "01016455098396", "222478686885",
                        TypeCompteur.LINKY_MONOPHASE, null, "Marseille",
                        "13000", OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                        Anomalie.AUCUNE),
                () -> construire("REL-1", "01016455098396", "222478686885",
                        TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, null,
                        "13000", OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                        Anomalie.AUCUNE),
                () -> construire("REL-1", "01016455098396", "222478686885",
                        TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                        null, OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                        Anomalie.AUCUNE),
                () -> construire("REL-1", "01016455098396", "222478686885",
                        TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                        "13000", null, DATE, TypeReleve.TELERELEVE, Anomalie.AUCUNE),
                () -> construire("REL-1", "01016455098396", "222478686885",
                        TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                        "13000", OptionTarifaire.BASE, null, TypeReleve.TELERELEVE,
                        Anomalie.AUCUNE),
                () -> construire("REL-1", "01016455098396", "222478686885",
                        TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                        "13000", OptionTarifaire.BASE, DATE, null, Anomalie.AUCUNE),
                () -> construire("REL-1", "01016455098396", "222478686885",
                        TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                        "13000", OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                        null)
        );
    }

    @Test
    void conserveToutesLesValeursDUnReleveValide() {
        Releve releve = new Releve(
                "REL-0000001", "01016455098396", "222478686885",
                TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                "13000", 9, OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                1_000, null, null, 711, Anomalie.AUCUNE, "RAS");

        assertThat(releve.idReleve()).isEqualTo("REL-0000001");
        assertThat(releve.pdl()).isEqualTo("01016455098396");
        assertThat(releve.codePostal()).isEqualTo("13000");
        assertThat(releve.puissanceSouscriteKva()).isEqualTo(9);
        assertThat(releve.consommationKwh()).isEqualTo(711);
        assertThat(releve.commentaire()).isEqualTo("RAS");
    }

    @Test
    void remplaceUnCommentaireAbsentParUneChaineVide() {
        Releve releve = construire("REL-1", "01016455098396", "222478686885",
                TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                "13000", OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                Anomalie.AUCUNE);

        assertThat(releve.commentaire()).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("champsObligatoiresAbsents")
    void refuseUnChampObligatoireAbsent(Executable creation) {
        assertThatThrownBy(creation::execute)
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void refuseUnIdentifiantUnPdlOuUnNumeroDeCompteurVide(String vide) {
        assertThatThrownBy(() -> construire(vide, "01016455098396", "222478686885",
                TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                "13000", OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                Anomalie.AUCUNE)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> construire("REL-1", vide, "222478686885",
                TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                "13000", OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                Anomalie.AUCUNE)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> construire("REL-1", "01016455098396", vide,
                TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                "13000", OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                Anomalie.AUCUNE)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -3})
    void refuseUnePuissanceSouscriteNulleOuNegative(int puissance) {
        assertThatThrownBy(() -> new Releve(
                "REL-1", "01016455098396", "222478686885",
                TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                "13000", puissance, OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                1_000, null, null, 711, Anomalie.AUCUNE, ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("puissance");
    }

    @Test
    void refuseUneConsommationNegative() {
        assertThatThrownBy(() -> new Releve(
                "REL-1", "01016455098396", "222478686885",
                TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                "13000", 9, OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                1_000, null, null, -1, Anomalie.AUCUNE, ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("consommation");
    }

    @Test
    void accepteUneConsommationNulle() {
        Releve releve = new Releve(
                "REL-1", "01016455098396", "222478686885",
                TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                "13000", 9, OptionTarifaire.BASE, DATE, TypeReleve.TELERELEVE,
                1_000, null, null, 0, Anomalie.CONSOMMATION_NULLE, "");

        assertThat(releve.consommationKwh()).isZero();
    }

    private static Releve construire(
            String id, String pdl, String compteur, TypeCompteur typeCompteur,
            Segment segment, String commune, String codePostal,
            OptionTarifaire option, LocalDate date, TypeReleve typeReleve,
            Anomalie anomalie) {
        return new Releve(id, pdl, compteur, typeCompteur, segment, commune,
                codePostal, 9, option, date, typeReleve,
                1_000, null, null, 711, anomalie, null);
    }
}