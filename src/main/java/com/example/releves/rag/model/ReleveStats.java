package com.example.releves.rag.model;

public record ReleveStats(
        long nombreReleves,
        long nombrePdl,
        long totalKwh
) {

    public boolean isEmpty() {
        return nombreReleves == 0;
    }

    public double moyenneKwh() {
        return nombreReleves == 0
                ? 0.0
                : (double) totalKwh / nombreReleves;
    }
}