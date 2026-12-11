package com.example.releves.config;

import org.junit.jupiter.api.Test;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TelegramConfigTest {

    private final TelegramConfig config = new TelegramConfig();

    @Test
    void refuseDeCreerLeClientTelegramSansJeton() {
        TelegramProperties sansJeton =
                new TelegramProperties(true, "", Set.of(), 4, 50);

        assertThatThrownBy(() -> config.telegramClient(sansJeton))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("TELEGRAM_BOT_TOKEN");
    }

    @Test
    void refuseDeCreerLeClientTelegramQuandLeJetonEstNull() {
        TelegramProperties jetonNull =
                new TelegramProperties(true, null, Set.of(), 4, 50);

        assertThatThrownBy(() -> config.telegramClient(jetonNull))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void creeLeClientTelegramQuandLeJetonEstPresent() {
        TelegramProperties avecJeton =
                new TelegramProperties(true, "123456:jeton-de-test", Set.of(), 4, 50);

        TelegramClient client = config.telegramClient(avecJeton);

        assertThat(client).isNotNull();
    }

    @Test
    void rejetteUneQuestionQuandLesThreadsEtLaFileSontPleins() throws Exception {
        TelegramProperties properties =
                new TelegramProperties(true, "t", Set.of(), 1, 1);
        ExecutorService executor = config.telegramQuestionExecutor(properties);
        CountDownLatch demarree = new CountDownLatch(1);
        CountDownLatch liberation = new CountDownLatch(1);
        Runnable bloquante = () -> {
            demarree.countDown();
            attendre(liberation);
        };

        try {
            executor.execute(bloquante);
            assertThat(demarree.await(2, TimeUnit.SECONDS)).isTrue();
            executor.execute(() -> attendre(liberation));

            assertThatThrownBy(() -> executor.execute(() -> { }))
                    .isInstanceOf(RejectedExecutionException.class);
        } finally {
            liberation.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void executeLesQuestionsDansDesThreadsDemonsNommesTelegramQuestion()
            throws Exception {
        ExecutorService executor = config.telegramQuestionExecutor(
                new TelegramProperties(true, "t", Set.of(), 1, 1));

        try {
            Future<String> nom = executor.submit(
                    () -> Thread.currentThread().getName());
            Future<Boolean> demon = executor.submit(
                    () -> Thread.currentThread().isDaemon());

            assertThat(nom.get(2, TimeUnit.SECONDS))
                    .startsWith("telegram-question-");
            assertThat(demon.get(2, TimeUnit.SECONDS)).isTrue();
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void planifieLIndicateurDeSaisieDansUnThreadDemonDedie() throws Exception {
        ScheduledExecutorService scheduler = config.telegramTypingScheduler();

        try {
            Future<String> nom = scheduler.schedule(
                    () -> Thread.currentThread().getName(),
                    0, TimeUnit.MILLISECONDS);

            assertThat(nom.get(2, TimeUnit.SECONDS))
                    .startsWith("telegram-typing-");
            assertThat(((ScheduledThreadPoolExecutor) scheduler)
                    .getRemoveOnCancelPolicy()).isTrue();
        } finally {
            scheduler.shutdownNow();
        }
    }

    private static void attendre(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}