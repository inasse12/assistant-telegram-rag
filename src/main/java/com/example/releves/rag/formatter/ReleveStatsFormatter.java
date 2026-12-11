package com.example.releves.rag.formatter;

import com.example.releves.rag.model.AggregationType;
import com.example.releves.rag.model.ReleveFilter;
import com.example.releves.rag.model.ReleveStats;

import org.springframework.stereotype.Component;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class ReleveStatsFormatter {

    public static final String AUCUN_RELEVE =
            "Aucun relevé ne correspond à ces critères.";

    private static final String[] MOIS = {
            "janvier", "février", "mars", "avril", "mai", "juin",
            "juillet", "août", "septembre", "octobre", "novembre", "décembre"
    };

    private static final Map<String, String> ANOMALIES = Map.of(
            "SURCONSOMMATION", "surconsommation",
            "DEFAUT_COMMUNICATION", "défaut de communication",
            "CONSOMMATION_NULLE", "consommation nulle",
            "DEFAUT_MATERIEL", "défaut matériel",
            "INDEX_INCOHERENT", "index incohérent",
            "COMPTEUR_INACCESSIBLE", "compteur inaccessible",
            "SUSPICION_FRAUDE", "suspicion de fraude",
            "AUCUNE", "aucune anomalie"
    );

    public String format(
            AggregationType type,
            ReleveFilter filter,
            ReleveStats stats
    ) {

        if (stats.isEmpty()) {
            return AUCUN_RELEVE;
        }

        String perimetre = perimetre(filter);

        return switch (type) {

            case TOTAL -> "La consommation totale "
                    + (filter.pdl() == null ? "des relevés" : "du PDL " + filter.pdl())
                    + perimetreSansPdl(filter)
                    + " est de " + entier(stats.totalKwh()) + " kWh ("
                    + releves(stats.nombreReleves())
                    + (filter.pdl() == null ? ", " + pdl(stats.nombrePdl()) : "")
                    + ").";

            case MOYENNE -> "La consommation moyenne par relevé"
                    + (filter.pdl() == null ? "" : " du PDL " + filter.pdl())
                    + perimetreSansPdl(filter)
                    + " est de " + decimal(stats.moyenneKwh()) + " kWh (sur "
                    + releves(stats.nombreReleves()) + ").";

            case NOMBRE -> "Il y a " + releves(stats.nombreReleves())
                    + perimetre
                    + (filter.pdl() == null
                    ? " (" + pdl(stats.nombrePdl()) + " concerné"
                    + (stats.nombrePdl() > 1 ? "s" : "") + ")"
                    : "")
                    + ".";
        };
    }

    private String perimetre(ReleveFilter filter) {
        return join(parties(filter, true));
    }

    private String perimetreSansPdl(ReleveFilter filter) {
        return join(parties(filter, false));
    }

    private List<String> parties(ReleveFilter filter, boolean avecPdl) {

        List<String> parties = new ArrayList<>();

        if (avecPdl && filter.pdl() != null) {
            parties.add("pour le PDL " + filter.pdl());
        }

        if (filter.commune() != null) {
            parties.add("à " + filter.commune());
        }

        String periode = periode(filter);
        if (periode != null) {
            parties.add(periode);
        }

        if (filter.anomalie() != null) {
            parties.add("avec l'anomalie « "
                    + ANOMALIES.getOrDefault(
                    filter.anomalie(),
                    filter.anomalie().toLowerCase(Locale.ROOT)
            ) + " »");
        }

        return parties;
    }

    private String periode(ReleveFilter filter) {

        Integer mois = filter.mois();
        Integer annee = filter.annee();

        if (mois != null && mois >= 1 && mois <= 12) {
            String nom = MOIS[mois - 1];
            return annee == null ? "en " + nom : "en " + nom + " " + annee;
        }

        return annee == null ? null : "en " + annee;
    }

    private static String join(List<String> parties) {
        return parties.isEmpty() ? "" : " " + String.join(" ", parties);
    }

    private static String releves(long n) {
        return entier(n) + (n > 1 ? " relevés" : " relevé");
    }

    private static String pdl(long n) {
        return entier(n) + " PDL";
    }

    private static String entier(long valeur) {
        return format("#,##0", valeur);
    }

    private static String decimal(double valeur) {
        return format("#,##0.0", valeur);
    }

    private static String format(String pattern, Object valeur) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.FRANCE);
        symbols.setGroupingSeparator(' ');
        symbols.setDecimalSeparator(',');
        DecimalFormat format = new DecimalFormat(pattern, symbols);
        return valeur instanceof Long l ? format.format(l) : format.format((Double) valeur);
    }
}