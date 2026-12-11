
package com.example.releves.releve.reader;

import com.example.releves.releve.model.OptionTarifaire;
import com.example.releves.releve.model.Releve;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class ReleveValidator {


    public void validate(Releve releve) {

        Objects.requireNonNull(
                releve,
                "Le relevé à valider ne doit pas être null."
        );

        validateIndexes(
                releve.optionTarifaire(),
                releve.indexBaseKwh(),
                releve.indexHpKwh(),
                releve.indexHcKwh()
        );
    }


    private void validateIndexes(
            OptionTarifaire optionTarifaire,
            Integer indexBaseKwh,
            Integer indexHpKwh,
            Integer indexHcKwh
    ) {

        if (optionTarifaire == OptionTarifaire.BASE) {

            if (indexBaseKwh == null) {
                throw new IllegalArgumentException(
                        "Le champ 'index_base_kwh' est obligatoire "
                                + "pour l'option tarifaire BASE."
                );
            }

            if (indexHpKwh != null || indexHcKwh != null) {
                throw new IllegalArgumentException(
                        "Les champs 'index_hp_kwh' et 'index_hc_kwh' "
                                + "doivent être vides pour l'option BASE."
                );
            }

        } else if (optionTarifaire == OptionTarifaire.HPHC) {

            if (indexHpKwh == null || indexHcKwh == null) {
                throw new IllegalArgumentException(
                        "Les champs 'index_hp_kwh' et 'index_hc_kwh' "
                                + "sont obligatoires pour l'option HPHC."
                );
            }

            if (indexBaseKwh != null) {
                throw new IllegalArgumentException(
                        "Le champ 'index_base_kwh' doit être vide "
                                + "pour l'option HPHC."
                );
            }
        }

        validateNonNegativeIndex(indexBaseKwh, "index_base_kwh");
        validateNonNegativeIndex(indexHpKwh, "index_hp_kwh");
        validateNonNegativeIndex(indexHcKwh, "index_hc_kwh");
    }


    private void validateNonNegativeIndex(
            Integer value,
            String fieldName
    ) {

        if (value != null && value < 0) {
            throw new IllegalArgumentException(
                    "Le champ '" + fieldName + "' ne peut pas être négatif."
            );
        }
    }
}
