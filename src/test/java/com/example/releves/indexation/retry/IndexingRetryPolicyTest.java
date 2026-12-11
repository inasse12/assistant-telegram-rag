package com.example.releves.indexation.retry;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.client.ResourceAccessException;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.sql.SQLException;
import java.sql.SQLTransientException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IndexingRetryPolicyTest {

    private final PolitiqueSansAttente policy = new PolitiqueSansAttente();

    static Stream<RuntimeException> erreursTemporaires() {
        return Stream.of(
                new QueryTimeoutException("délai dépassé"),
                new DataAccessResourceFailureException("base indisponible"),
                new CannotCreateTransactionException("transaction impossible"),
                new ResourceAccessException("Ollama injoignable"),
                new RuntimeException("enveloppe", new SQLTransientException("transitoire")),
                new RuntimeException("enveloppe", new ConnectException("refusée")),
                new RuntimeException("enveloppe", new SocketTimeoutException("trop lent"))
        );
    }

    @Test
    void renvoieLeResultatSansAttenteQuandLOperationReussitDuPremierCoup() {
        String resultat = policy.execute(() -> "ok", 1);

        assertThat(resultat).isEqualTo("ok");
        assertThat(policy.attentes).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("erreursTemporaires")
    void reessaieUneFoisApresUneErreurTemporaire(RuntimeException erreur) {
        AtomicInteger appels = new AtomicInteger();

        String resultat = policy.execute(() -> {
            if (appels.incrementAndGet() == 1) {
                throw erreur;
            }
            return "ok";
        }, 1);

        assertThat(resultat).isEqualTo("ok");
        assertThat(appels).hasValue(2);
        assertThat(policy.attentes).containsExactly(2_000L);
    }

    @Test
    void doubleLAttenteAChaqueNouvelleTentativeApresDeuxEchecs() {
        AtomicInteger appels = new AtomicInteger();

        String resultat = policy.execute(() -> {
            if (appels.incrementAndGet() <= 2) {
                throw new DataAccessResourceFailureException("base indisponible");
            }
            return "ok";
        }, 1);

        assertThat(resultat).isEqualTo("ok");
        assertThat(appels).hasValue(3);
        assertThat(policy.attentes).containsExactly(2_000L, 4_000L);
    }

    @Test
    void abandonneApresQuatreTentativesEtRelanceLErreurOriginale() {
        AtomicInteger appels = new AtomicInteger();
        DataAccessResourceFailureException erreur =
                new DataAccessResourceFailureException("base indisponible");

        assertThatThrownBy(() -> policy.execute(() -> {
            appels.incrementAndGet();
            throw erreur;
        }, 1)).isSameAs(erreur);

        assertThat(appels).hasValue(4);
        assertThat(policy.attentes).containsExactly(2_000L, 4_000L, 8_000L);
    }

    @Test
    void neReessaiePasUneErreurNonTemporaire() {
        AtomicInteger appels = new AtomicInteger();

        assertThatThrownBy(() -> policy.execute(() -> {
            appels.incrementAndGet();
            throw new IllegalArgumentException("données invalides");
        }, 1)).isInstanceOf(IllegalArgumentException.class);

        assertThat(appels).hasValue(1);
        assertThat(policy.attentes).isEmpty();
    }

    @Test
    void neReessaiePasUneErreurSqlNonTransitoireEnveloppee() {
        AtomicInteger appels = new AtomicInteger();

        assertThatThrownBy(() -> policy.execute(() -> {
            appels.incrementAndGet();
            throw new RuntimeException("enveloppe", new SQLException("contrainte violée"));
        }, 1)).isInstanceOf(RuntimeException.class);

        assertThat(appels).hasValue(1);
    }

    @Test
    void neBouclePasSurUneErreurQuiSeLitCommeSaPropreCause() {
        AtomicInteger appels = new AtomicInteger();
        RuntimeException circulaire = new RuntimeException("circulaire") {
            @Override
            public synchronized Throwable getCause() {
                return this;
            }
        };

        assertThatThrownBy(() -> policy.execute(() -> {
            appels.incrementAndGet();
            throw circulaire;
        }, 1)).isSameAs(circulaire);

        assertThat(appels).hasValue(1);
    }

    @Test
    void attendReellementLeDelaiDemande() {
        long avant = System.nanoTime();

        new IndexingRetryPolicy().waitBeforeRetry(20);

        assertThat((System.nanoTime() - avant) / 1_000_000).isGreaterThanOrEqualTo(15);
    }

    @Test
    void conserveLInterruptionDuThreadQuandLAttenteEstInterrompue() {
        Thread.currentThread().interrupt();

        try {
            assertThatThrownBy(() -> new IndexingRetryPolicy().waitBeforeRetry(1_000))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("interrompue");

            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        } finally {
            Thread.interrupted();
        }
    }

    private static class PolitiqueSansAttente extends IndexingRetryPolicy {

        private final List<Long> attentes = new ArrayList<>();

        @Override
        protected void waitBeforeRetry(long delayMillis) {
            attentes.add(delayMillis);
        }
    }
}