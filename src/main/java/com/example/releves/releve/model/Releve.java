package com.example.releves.releve.model;

import java.time.LocalDate;
import java.util.Objects;

public record Releve(

        String idReleve,
        String pdl,
        String numeroCompteur,
        TypeCompteur typeCompteur,
        Segment segment,
        String commune,
        String codePostal,
        int puissanceSouscriteKva,
        OptionTarifaire optionTarifaire,
        LocalDate dateReleve,
        TypeReleve typeReleve,
        Integer indexBaseKwh,
        Integer indexHpKwh,
        Integer indexHcKwh,
        int consommationKwh,
        Anomalie anomalie,
        String commentaire

) {
    public Releve {
        Objects.requireNonNull(idReleve, "L'identifiant est obligatoire");
        Objects.requireNonNull(pdl, "Le PDL est obligatoire");
        Objects.requireNonNull(numeroCompteur, "Le numéro de compteur est obligatoire");
        Objects.requireNonNull(typeCompteur, "Le type de compteur est obligatoire");
        Objects.requireNonNull(segment, "Le segment est obligatoire");
        Objects.requireNonNull(commune, "La commune est obligatoire");
        Objects.requireNonNull(codePostal, "Le code postal est obligatoire");
        Objects.requireNonNull(optionTarifaire, "L'option tarifaire est obligatoire");
        Objects.requireNonNull(dateReleve, "La date du relevé est obligatoire");
        Objects.requireNonNull(typeReleve, "Le type de relevé est obligatoire");
        Objects.requireNonNull(anomalie, "L'anomalie est obligatoire");

        if (idReleve.isBlank() || pdl.isBlank() || numeroCompteur.isBlank()) {
            throw new IllegalArgumentException(
                    "L'identifiant, le PDL et le numéro de compteur ne peuvent pas être vides"
            );
        }

        if (puissanceSouscriteKva <= 0 || consommationKwh < 0) {
            throw new IllegalArgumentException(
                    "La puissance doit être positive et la consommation non négative"
            );
        }

        commentaire = commentaire == null ? "" : commentaire;
    }
}


