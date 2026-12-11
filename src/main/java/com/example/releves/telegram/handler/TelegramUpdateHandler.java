package com.example.releves.telegram.handler;


import com.example.releves.config.TelegramProperties;
import com.example.releves.rag.service.RagService;

import com.example.releves.telegram.client.TelegramApi;
import com.example.releves.telegram.model.TelegramUpdate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(prefix = "app.telegram", name = "enabled", havingValue = "true")
public class TelegramUpdateHandler {

    static final String HELP_MESSAGE = """
            Bonjour ! Je réponds en français aux questions sur les relevés \
            de compteurs électriques, uniquement à partir des relevés retrouvés \
            dans la base. Je cite le PDL et la date des relevés utilisés.

            Exemples de questions :
            • Quelle est la consommation du PDL 01016455098396 en janvier 2026 ?
            • Quels compteurs présentent des signes de fraude ?
            • Y a-t-il des relevés impossibles à cause d'un animal ?

            Je ne calcule pas de totaux ni de comptages sur l'ensemble des relevés.
            Tapez /aide pour revoir ce message.""";

    static final String ERROR_MESSAGE =
            "Désolé, je ne peux pas répondre pour le moment : "
                    + "une erreur est survenue. Merci de réessayer dans quelques instants.";

    static final String BUSY_MESSAGE =
            "Je traite déjà beaucoup de questions. "
                    + "Merci de réessayer dans quelques instants.";

    static final String EMPTY_ANSWER_MESSAGE =
            "Je n'ai pas de réponse à vous fournir.";

    private static final long TYPING_REFRESH_SECONDS = 4;

    private static final Logger log =
            LoggerFactory.getLogger(TelegramUpdateHandler.class);

    private final TelegramApi api;

    private final RagService ragService;

    private final TelegramProperties properties;

    private final Executor questionExecutor;

    private final ScheduledExecutorService typingScheduler;

    public TelegramUpdateHandler(
            TelegramApi api,
            RagService ragService,
            TelegramProperties properties,
            @Qualifier("telegramQuestionExecutor") Executor questionExecutor,
            @Qualifier("telegramTypingScheduler") ScheduledExecutorService typingScheduler
    ) {

        this.api = api;
        this.ragService = ragService;
        this.properties = properties;
        this.questionExecutor = questionExecutor;
        this.typingScheduler = typingScheduler;
    }

    public void handle(TelegramUpdate update) {

        TelegramUpdate.Message message = update.message();

        if (message == null
                || message.chat() == null
                || message.text() == null
                || message.text().isBlank()) {

            return;
        }

        long chatId = message.chat().id();

        String text = message.text().strip();

        if (!properties.allowedChatIds().contains(chatId)) {

            log.warn("Conversation non autorisée : chatId={}", chatId);

            safeSend(chatId, unauthorizedMessage(chatId));

            return;
        }

        switch (commandOf(text)) {

            case "/start", "/aide" -> safeSend(chatId, HELP_MESSAGE);

            default -> submitQuestion(chatId, text);
        }
    }

    private void submitQuestion(long chatId, String question) {

        try {

            questionExecutor.execute(() -> answer(chatId, question));

        } catch (RejectedExecutionException e) {

            log.warn("File d'attente pleine : chatId={}", chatId);

            safeSend(chatId, BUSY_MESSAGE);
        }
    }

    private void answer(long chatId, String question) {

           safeTyping(chatId);

        ScheduledFuture<?> typing = typingScheduler.scheduleAtFixedRate(
                () -> safeTyping(chatId),
                TYPING_REFRESH_SECONDS,
                TYPING_REFRESH_SECONDS,
                TimeUnit.SECONDS
        );

        try {

            List<String> parts =
                    MessageSplitter.split(ragService.answer(question));

            if (parts.isEmpty()) {
                parts = List.of(EMPTY_ANSWER_MESSAGE);
            }

            for (String part : parts) {
                api.sendMessage(chatId, part);
            }

        } catch (Exception e) {


            log.error(
                    "Échec du traitement d'une question : chatId={}, longueur={}",
                    chatId,
                    question.length(),
                    e
            );

            safeSend(chatId, ERROR_MESSAGE);

        } finally {

            typing.cancel(false);
        }
    }

    private void safeSend(long chatId, String text) {

        try {

            api.sendMessage(chatId, text);

        } catch (Exception e) {

            log.error("Envoi impossible : chatId={}", chatId, e);
        }
    }

    private void safeTyping(long chatId) {

        try {

            api.sendTyping(chatId);

        } catch (Exception e) {

            log.warn("Indicateur de saisie impossible : chatId={} ({})",
                    chatId, e.getMessage());
        }
    }

    private static String unauthorizedMessage(long chatId) {

        return "Accès non autorisé. Votre identifiant de conversation est "
                + chatId
                + " : demandez à l'administrateur de l'ajouter à la liste blanche.";
    }


    private static String commandOf(String text) {

        if (!text.startsWith("/")) {
            return "";
        }

        String first = text.split("\\s+", 2)[0].toLowerCase(Locale.ROOT);

        int at = first.indexOf('@');

        return at < 0 ? first : first.substring(0, at);
    }
}