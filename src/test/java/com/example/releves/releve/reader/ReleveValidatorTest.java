package com.example.releves.releve.reader;

import com.example.releves.releve.model.Anomalie;
import com.example.releves.releve.model.OptionTarifaire;
import com.example.releves.releve.model.Releve;
import com.example.releves.releve.model.Segment;
import com.example.releves.releve.model.TypeCompteur;
import com.example.releves.releve.model.TypeReleve;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReleveValidatorTest {

    private final ReleveValidator validator = new ReleveValidator();

    @Test
    void refuseUnReleveNull() {
        assertThatThrownBy(() -> validator.validate(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void accepteUnReleveBaseAvecSeulementLIndexDeBase() {
        assertThatCode(() -> validator.validate(
                releve(OptionTarifaire.BASE, 1_000, null, null)))
                .doesNotThrowAnyException();
    }

    @Test
    void accepteUnReleveHphcAvecLesIndexHeuresPleinesEtCreuses() {
        assertThatCode(() -> validator.validate(
                releve(OptionTarifaire.HPHC, null, 16_688, 14_816)))
                .doesNotThrowAnyException();
    }

    @Test
    void accepteDesIndexNulsCarIlsRestentPositifsOuNuls() {
        assertThatCode(() -> validator.validate(
                releve(OptionTarifaire.BASE, 0, null, null)))
                .doesNotThrowAnyException();
    }

    @Test
    void refuseUnReleveBaseSansIndexDeBase() {
        assertThatThrownBy(() -> validator.validate(
                releve(OptionTarifaire.BASE, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("index_base_kwh");
    }

    @Test
    void refuseUnReleveBaseAvecUnIndexHeuresPleines() {
        assertThatThrownBy(() -> validator.validate(
                releve(OptionTarifaire.BASE, 1_000, 5, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("index_hp_kwh");
    }

    @Test
    void refuseUnReleveBaseAvecUnIndexHeuresCreuses() {
        assertThatThrownBy(() -> validator.validate(
                releve(OptionTarifaire.BASE, 1_000, null, 5)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("index_hc_kwh");
    }

    @Test
    void refuseUnReleveHphcSansIndexHeuresPleines() {
        assertThatThrownBy(() -> validator.validate(
                releve(OptionTarifaire.HPHC, null, null, 14_816)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("HPHC");
    }

    @Test
    void refuseUnReleveHphcSansIndexHeuresCreuses() {
        assertThatThrownBy(() -> validator.validate(
                releve(OptionTarifaire.HPHC, null, 16_688, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("HPHC");
    }

    @Test
    void refuseUnReleveHphcAvecUnIndexDeBase() {
        assertThatThrownBy(() -> validator.validate(
                releve(OptionTarifaire.HPHC, 1_000, 16_688, 14_816)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("index_base_kwh");
    }

    @Test
    void refuseUnIndexDeBaseNegatif() {
        assertThatThrownBy(() -> validator.validate(
                releve(OptionTarifaire.BASE, -1, null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("négatif");
    }

    @Test
    void refuseUnIndexHeuresPleinesNegatif() {
        assertThatThrownBy(() -> validator.validate(
                releve(OptionTarifaire.HPHC, null, -1, 14_816)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("index_hp_kwh");
    }

    @Test
    void refuseUnIndexHeuresCreusesNegatif() {
        assertThatThrownBy(() -> validator.validate(
                releve(OptionTarifaire.HPHC, null, 16_688, -1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("index_hc_kwh");
    }

    private static Releve releve(
            OptionTarifaire option, Integer base, Integer hp, Integer hc) {
        return new Releve(
                "REL-0000001", "01016455098396", "222478686885",
                TypeCompteur.LINKY_MONOPHASE, Segment.RESIDENTIEL, "Marseille",
                "13000", 9, option, LocalDate.of(2026, 1, 23),
                TypeReleve.TELERELEVE, base, hp, hc, 711, Anomalie.AUCUNE, "");
    }
}