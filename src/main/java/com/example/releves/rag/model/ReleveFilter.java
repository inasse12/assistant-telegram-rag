package com.example.releves.rag.model;

public record ReleveFilter(
        String idReleve,
        String pdl,
        Integer annee,
        Integer mois,
        String commune,
        String anomalie
) {

    public boolean isEmpty() {
        return idReleve == null
                && pdl == null
                && annee == null
                && mois == null
                && commune == null
                && anomalie == null;
    }
}