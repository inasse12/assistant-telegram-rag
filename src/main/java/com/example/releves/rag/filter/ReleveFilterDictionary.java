package com.example.releves.rag.filter;

import com.example.releves.rag.catalog.CommuneCatalog;

import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class ReleveFilterDictionary {

    private static final Map<String, Integer> MONTHS =
            Map.ofEntries(
                    Map.entry("janvier", 1),
                    Map.entry("fevrier", 2),
                    Map.entry("mars", 3),
                    Map.entry("avril", 4),
                    Map.entry("mai", 5),
                    Map.entry("juin", 6),
                    Map.entry("juillet", 7),
                    Map.entry("aout", 8),
                    Map.entry("septembre", 9),
                    Map.entry("octobre", 10),
                    Map.entry("novembre", 11),
                    Map.entry("decembre", 12)
            );

    private static final Map<String, List<String>> ANOMALIES =
            Map.ofEntries(

                    Map.entry(
                            "SURCONSOMMATION",
                            List.of(
                                    "surconsommation",
                                    "consommation excessive",
                                    "consommation anormalement elevee"
                            )
                    ),

                    Map.entry(
                            "DEFAUT_COMMUNICATION",
                            List.of(
                                    "defaut de communication",
                                    "defaut communication",
                                    "probleme de communication",
                                    "compteur muet"
                            )
                    ),

                    Map.entry(
                            "CONSOMMATION_NULLE",
                            List.of(
                                    "consommation nulle",
                                    "consommation zero",
                                    "aucune consommation"
                            )
                    ),

                    Map.entry(
                            "DEFAUT_MATERIEL",
                            List.of(
                                    "defaut materiel",
                                    "panne materielle",
                                    "compteur defectueux",
                                    "coffret defectueux"
                            )
                    ),

                    Map.entry(
                            "INDEX_INCOHERENT",
                            List.of(
                                    "index incoherent",
                                    "incoherence d'index",
                                    "index inferieur au precedent"
                            )
                    ),

                    Map.entry(
                            "COMPTEUR_INACCESSIBLE",
                            List.of(
                                    "compteur inaccessible",
                                    "compteur inatteignable",
                                    "acces impossible au compteur"
                            )
                    ),

                    Map.entry(
                            "SUSPICION_FRAUDE",
                            List.of(
                                    "fraude",
                                    "suspicion de fraude",
                                    "signes de fraude",
                                    "compteur shunte",
                                    "manipulation du comptage"
                            )
                    ),

                    Map.entry(
                            "AUCUNE",
                            List.of(
                                    "sans anomalie",
                                    "aucune anomalie",
                                    "pas d'anomalie"
                            )
                    )
            );

    private final CommuneCatalog communeCatalog;

    public ReleveFilterDictionary(
            CommuneCatalog communeCatalog
    ) {
        this.communeCatalog = communeCatalog;
    }

    public Map<String, Integer> months() {

        return MONTHS;
    }

    public Map<String, List<String>> anomalies() {

        return ANOMALIES;
    }

    public Map<String, String> communes() {

        Map<String, String> result =
                new LinkedHashMap<>();

        for (String commune : communeCatalog.communes()) {

            result.put(
                    normalize(commune),
                    commune
            );
        }

        return Collections.unmodifiableMap(result);
    }

    public static String normalize(String value) {

        return Normalizer.normalize(
                        value.toLowerCase(Locale.ROOT),
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}", "")
                .replace('\u2019', '\'')
                .replace('_', ' ')
                .replaceAll("\\s+", " ")
                .strip();
    }
}