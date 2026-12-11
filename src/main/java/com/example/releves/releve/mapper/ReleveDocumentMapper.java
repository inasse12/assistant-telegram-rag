package com.example.releves.releve.mapper;


import com.example.releves.releve.model.Releve;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Component
public class ReleveDocumentMapper {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public Document toDocument(Releve releve) {
        Objects.requireNonNull(releve, "Le relevé ne doit pas être null.");

        String id = generateDocumentId(releve.idReleve());
        String text = buildDocumentText(releve);
        Map<String, Object> metadata = buildMetadata(releve);

        return new Document(id, text, metadata);
    }

    private String generateDocumentId(String idReleve) {
        if (idReleve == null || idReleve.isBlank()) {
            throw new IllegalArgumentException(
                    "L'identifiant du relevé est obligatoire."
            );
        }

        String value = "releve:" + idReleve.strip();

        return UUID.nameUUIDFromBytes(
                value.getBytes(StandardCharsets.UTF_8)
        ).toString();
    }

    private String buildDocumentText(Releve releve) {
        StringBuilder text = new StringBuilder();

        text.append("Le relevé numéro ")
                .append(releve.idReleve())
                .append(" concerne le point de livraison ")
                .append(releve.pdl())
                .append(", situé à ")
                .append(releve.commune())
                .append(" (code postal ")
                .append(releve.codePostal())
                .append("). ");

        text.append("Il a été effectué le ")
                .append(releve.dateReleve().format(DATE_FORMATTER))
                .append(".");

        text.append(" Le compteur numéro ")
                .append(releve.numeroCompteur())
                .append(" est de type ")
                .append(releve.typeCompteur())
                .append(".");

        text.append(" Le segment est ")
                .append(releve.segment())
                .append(" et la puissance souscrite est de ")
                .append(releve.puissanceSouscriteKva())
                .append(" kVA.");

        text.append(" L'option tarifaire est ")
                .append(releve.optionTarifaire())
                .append(".");

        text.append(" Le type de relevé est ")
                .append(releve.typeReleve())
                .append(".");

        appendIndexes(text, releve);

        text.append(" La consommation enregistrée depuis le relevé précédent est de ")
                .append(releve.consommationKwh())
                .append(" kWh.");

        text.append(" L'anomalie associée à ce relevé est : ")
                .append(releve.anomalie())
                .append(".");

        if (releve.commentaire() != null
                && !releve.commentaire().isBlank()) {
            String commentaire = releve.commentaire().strip();
            text.append(" Commentaire : ").append(commentaire);
            if (!commentaire.endsWith(".")) {
                text.append(".");
            }
        }
        return text.toString();
    }

    private void appendIndexes(StringBuilder text, Releve releve) {
        if (releve.indexBaseKwh() != null) {
            text.append(" L'index de base est de ")
                    .append(releve.indexBaseKwh())
                    .append(" kWh.");
        }

        if (releve.indexHpKwh() != null) {
            text.append(" L'index en heures pleines est de ")
                    .append(releve.indexHpKwh())
                    .append(" kWh.");
        }

        if (releve.indexHcKwh() != null) {
            text.append(" L'index en heures creuses est de ")
                    .append(releve.indexHcKwh())
                    .append(" kWh.");
        }
    }

    private Map<String, Object> buildMetadata(Releve releve) {
        Map<String, Object> metadata = new LinkedHashMap<>();

        metadata.put("id_releve", releve.idReleve());
        metadata.put("pdl", releve.pdl());
        metadata.put("annee", releve.dateReleve().getYear());
        metadata.put("mois", releve.dateReleve().getMonthValue());
        metadata.put("commune", releve.commune());
        metadata.put("anomalie", releve.anomalie().name());

        return metadata;
    }
}
