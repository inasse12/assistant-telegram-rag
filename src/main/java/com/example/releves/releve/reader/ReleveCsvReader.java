
package com.example.releves.releve.reader;

import com.example.releves.releve.model.Releve;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Consumer;

@Component
public class ReleveCsvReader {

    private static final Logger log =
            LoggerFactory.getLogger(ReleveCsvReader.class);

    private final ReleveCsvLineParser lineParser;
    private final ReleveValidator validator;

    public ReleveCsvReader(
            ReleveCsvLineParser lineParser,
            ReleveValidator validator
    ) {
        this.lineParser = lineParser;
        this.validator = validator;
    }


    public ReadSummary read(
            Path path,
            Consumer<Releve> releveHandler,
            Consumer<RejectedLine> rejectionHandler,
            int limit

    ) throws IOException {

        Objects.requireNonNull(path, "Le chemin du fichier est obligatoire.");
        Objects.requireNonNull(releveHandler, "Le releveHandler est obligatoire.");
        Objects.requireNonNull(rejectionHandler, "Le rejectionHandler est obligatoire.");
        if (limit < 0) {
            throw new IllegalArgumentException(
                    "La limite ne peut pas être négative."
            );
        }

        long readCount = 0;
        long rejectedCount = 0;
        long lineNumber = 0;

        try (BufferedReader reader =
                     Files.newBufferedReader(path, StandardCharsets.UTF_8)) {

            String header = reader.readLine();
            lineNumber++;

            lineParser.validateHeader(header);

            String line;

            while ((line = reader.readLine()) != null
                    && (limit == 0 || readCount < limit)) {

                lineNumber++;
                Releve releve;

                try {
                     releve = lineParser.parseLine(line);

                    validator.validate(releve);


                } catch (IllegalArgumentException e) {

                    rejectedCount++;

                    RejectedLine rejectedLine =
                            new RejectedLine(lineNumber, e.getMessage());

                    rejectionHandler.accept(rejectedLine);

                    log.warn(
                            "Ligne {} rejetée : {}",
                            lineNumber,
                            e.getMessage()
                    );
                    continue;
                }
                releveHandler.accept(releve);
                readCount++;
            }
        }

        log.info(
                "Lecture CSV terminée : {} relevés lus, {} lignes rejetées.",
                readCount,
                rejectedCount
        );

        return new ReadSummary(readCount, rejectedCount);
    }


    public long countDataLines(Path path) throws IOException {

        Objects.requireNonNull(
                path,
                "Le chemin du fichier est obligatoire."
        );

        try (BufferedReader reader = Files.newBufferedReader(
                path,
                StandardCharsets.UTF_8
        )) {

            String header = reader.readLine();

            if (header == null) {
                throw new IllegalArgumentException(
                        "Le fichier CSV est vide."
                );
            }

            lineParser.validateHeader(header);

            long count = 0;

            while (reader.readLine() != null) {
                count++;
            }

            return count;
        }
    }


    public record ReadSummary(
            long readCount,
            long rejectedCount
    ) {}

    public record RejectedLine(
            long lineNumber,
            String reason
    ) {}
}
