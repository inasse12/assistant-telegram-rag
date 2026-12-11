
package com.example.releves.releve.reader;

import com.example.releves.releve.model.*;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;

@Component
public class ReleveCsvLineParser {

    private static final String SEPARATOR = ";";
    private static final int EXPECTED_COLUMNS = 17;

    private static final String[] EXPECTED_HEADER = {
            "id_releve",
            "pdl",
            "numero_compteur",
            "type_compteur",
            "segment",
            "commune",
            "code_postal",
            "puissance_souscrite_kva",
            "option_tarifaire",
            "date_releve",
            "type_releve",
            "index_base_kwh",
            "index_hp_kwh",
            "index_hc_kwh",
            "consommation_kwh",
            "anomalie",
            "commentaire"
    };


    public void validateHeader(String header) {

        if (header == null) {
            throw new IllegalArgumentException(
                    "Le fichier CSV est vide."
            );
        }


        if (header.startsWith("\uFEFF")) {
            header = header.substring(1);
        }

        String[] columns = header.split(SEPARATOR, -1);

        if (columns.length != EXPECTED_COLUMNS) {
            throw new IllegalArgumentException(
                    "Nombre de colonnes incorrect dans l'en-tête : "
                            + columns.length
                            + " au lieu de "
                            + EXPECTED_COLUMNS
            );
        }

        for (int i = 0; i < EXPECTED_COLUMNS; i++) {

            columns[i] = columns[i].strip();

            if (!EXPECTED_HEADER[i].equals(columns[i])) {
                throw new IllegalArgumentException(
                        "En-tête incorrect à la colonne "
                                + (i + 1)
                                + " : attendu '"
                                + EXPECTED_HEADER[i]
                                + "', trouvé '"
                                + columns[i]
                                + "'."
                );
            }
        }
    }


    public Releve parseLine(String line) {

        String[] columns = line.split(SEPARATOR, -1);

        if (columns.length != EXPECTED_COLUMNS) {
            throw new IllegalArgumentException(
                    "Nombre de colonnes incorrect : "
                            + columns.length
                            + " au lieu de "
                            + EXPECTED_COLUMNS
            );
        }

        String idReleve = required(columns[0], "id_releve");
        String pdl = required(columns[1], "pdl");
        String numeroCompteur = required(columns[2], "numero_compteur");

        TypeCompteur typeCompteur =
                parseEnum(columns[3], "type_compteur", TypeCompteur.class);

        Segment segment =
                parseEnum(columns[4], "segment", Segment.class);

        String commune = required(columns[5], "commune");
        String codePostal = required(columns[6], "code_postal");

        int puissanceSouscriteKva =
                parseRequiredInteger(
                        columns[7],
                        "puissance_souscrite_kva"
                );

        OptionTarifaire optionTarifaire =
                parseEnum(
                        columns[8],
                        "option_tarifaire",
                        OptionTarifaire.class
                );

        LocalDate dateReleve =
                parseDate(columns[9], "date_releve");

        TypeReleve typeReleve =
                parseEnum(columns[10], "type_releve", TypeReleve.class);

        Integer indexBaseKwh =
                parseOptionalInteger(columns[11], "index_base_kwh");

        Integer indexHpKwh =
                parseOptionalInteger(columns[12], "index_hp_kwh");

        Integer indexHcKwh =
                parseOptionalInteger(columns[13], "index_hc_kwh");

        int consommationKwh =
                parseRequiredInteger(
                        columns[14],
                        "consommation_kwh"
                );

        Anomalie anomalie =
                parseEnum(columns[15], "anomalie", Anomalie.class);


        String commentaire = columns[16].strip();

        return new Releve(
                idReleve,
                pdl,
                numeroCompteur,
                typeCompteur,
                segment,
                commune,
                codePostal,
                puissanceSouscriteKva,
                optionTarifaire,
                dateReleve,
                typeReleve,
                indexBaseKwh,
                indexHpKwh,
                indexHcKwh,
                consommationKwh,
                anomalie,
                commentaire
        );
    }


    private String required(String value, String fieldName) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Le champ '" + fieldName + "' est obligatoire."
            );
        }

        return value.strip();
    }


    private int parseRequiredInteger(
            String value,
            String fieldName
    ) {

        String cleanedValue = required(value, fieldName);

        try {
            return Integer.parseInt(cleanedValue);

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Valeur numérique invalide pour le champ '"
                            + fieldName
                            + "' : '"
                            + cleanedValue
                            + "'."
            );
        }
    }


    private Integer parseOptionalInteger(
            String value,
            String fieldName
    ) {

        if (value == null || value.isBlank()) {
            return null;
        }

        String cleanedValue = value.strip();

        try {
            return Integer.parseInt(cleanedValue);

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Valeur numérique invalide pour le champ '"
                            + fieldName
                            + "' : '"
                            + cleanedValue
                            + "'."
            );
        }
    }


    private <E extends Enum<E>> E parseEnum(
            String value,
            String fieldName,
            Class<E> enumType
    ) {

        String cleanedValue = required(value, fieldName);

        try {
            return Enum.valueOf(enumType, cleanedValue);

        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Valeur invalide pour le champ '"
                            + fieldName
                            + "' : '"
                            + cleanedValue
                            + "'. Valeurs autorisées : "
                            + Arrays.toString(enumType.getEnumConstants())
                            + "."
            );
        }
    }


    private LocalDate parseDate(
            String value,
            String fieldName
    ) {

        String cleanedValue = required(value, fieldName);

        try {
            return LocalDate.parse(cleanedValue);

        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Date invalide pour le champ '"
                            + fieldName
                            + "' : '"
                            + cleanedValue
                            + "'. Format attendu : yyyy-MM-dd."
            );
        }
    }
}
