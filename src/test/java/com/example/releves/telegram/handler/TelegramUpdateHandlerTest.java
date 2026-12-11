package com.example.releves.telegram.handler;

import com.example.releves.config.TelegramProperties;
import com.example.releves.rag.service.RagService;
import com.example.releves.telegram.client.TelegramApi;
import com.example.releves.telegram.client.TelegramApiException;
import com.example.releves.telegram.model.TelegramUpdate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TelegramUpdateHandlerTest {

    private static final long CHAT_AUTORISE = 100L;

    @Mock
    private TelegramApi api;

    @Mock
    private RagService ragService;

    @Mock
    private ScheduledExecutorService typingScheduler;

    @Mock
    private ScheduledFuture<?> typingTask;

    @Captor
    private ArgumentCaptor<String> textes;

    private TelegramUpdateHandler handler;

    @BeforeEach
    void initialiser() {
        doReturn(typingTask).when(typingScheduler).scheduleAtFixedRate(
                any(Runnable.class), anyLong(), anyLong(), any(TimeUnit.class));
        handler = handlerAvec(Runnable::run);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/start", "/aide", "/START", "/start@MonBot",
            "/aide quelque chose", "  /aide  "})
    void presenteLeBotEtTroisExemplesPourStartEtAide(String commande) {
        handler.handle(message(CHAT_AUTORISE, commande));

        verify(api).sendMessage(CHAT_AUTORISE, TelegramUpdateHandler.HELP_MESSAGE);
        verifyNoInteractions(ragService);
        assertThat(TelegramUpdateHandler.HELP_MESSAGE.split("•", -1)).hasSize(4);
    }

    @Test
    void repondDansLaConversationDOuVientLaQuestion() {
        when(ragService.answer("Quelle consommation ?")).thenReturn("711 kWh");

        handler.handle(message(CHAT_AUTORISE, "Quelle consommation ?"));

        verify(api).sendMessage(CHAT_AUTORISE, "711 kWh");
    }

    @Test
    void transmetLaQuestionSansEspacesAutourAuServiceRag() {
        when(ragService.answer("question")).thenReturn("réponse");

        handler.handle(message(CHAT_AUTORISE, "   question   "));

        verify(ragService).answer("question");
    }

    @Test
    void traiteUneCommandeInconnueCommeUneQuestion() {
        when(ragService.answer("/inconnue")).thenReturn("réponse");

        handler.handle(message(CHAT_AUTORISE, "/inconnue"));

        verify(ragService).answer("/inconnue");
        verify(api).sendMessage(CHAT_AUTORISE, "réponse");
    }

    @Test
    void afficheLIndicateurDeSaisieAvantLaReponseEtLArreteApres() {
        when(ragService.answer("q")).thenReturn("réponse");

        handler.handle(message(CHAT_AUTORISE, "q"));

        InOrder ordre = inOrder(api);
        ordre.verify(api).sendTyping(CHAT_AUTORISE);
        ordre.verify(api).sendMessage(CHAT_AUTORISE, "réponse");
        verify(typingTask).cancel(false);
    }

    @Test
    void rafraichitLIndicateurDeSaisieToutesLesQuatreSecondes() {
        when(ragService.answer("q")).thenReturn("réponse");

        handler.handle(message(CHAT_AUTORISE, "q"));

        ArgumentCaptor<Runnable> tache = ArgumentCaptor.forClass(Runnable.class);
        verify(typingScheduler).scheduleAtFixedRate(
                tache.capture(), eq(4L), eq(4L), eq(TimeUnit.SECONDS));
        tache.getValue().run();
        verify(api, times(2)).sendTyping(CHAT_AUTORISE);
    }

    @Test
    void ignoreUneErreurSurLIndicateurDeSaisieEtRepondQuandMeme() {
        doThrow(new TelegramApiException("saisie impossible"))
                .when(api).sendTyping(CHAT_AUTORISE);
        when(ragService.answer("q")).thenReturn("réponse");

        handler.handle(message(CHAT_AUTORISE, "q"));

        verify(api).sendMessage(CHAT_AUTORISE, "réponse");
    }

    @Test
    void decoupeUneReponseDePlusDe4096CaracteresEnPlusieursMessages() {
        when(ragService.answer("q")).thenReturn("x".repeat(5000));

        handler.handle(message(CHAT_AUTORISE, "q"));

        verify(api, times(2)).sendMessage(eq(CHAT_AUTORISE), textes.capture());
        assertThat(textes.getAllValues()).allSatisfy(
                texte -> assertThat(texte.length()).isLessThanOrEqualTo(4096));
        assertThat(String.join("", textes.getAllValues())).hasSize(5000);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void envoieUnMessageParDefautQuandLaReponseEstVide(String reponseVide) {
        when(ragService.answer("q")).thenReturn(reponseVide);

        handler.handle(message(CHAT_AUTORISE, "q"));

        verify(api).sendMessage(CHAT_AUTORISE, TelegramUpdateHandler.EMPTY_ANSWER_MESSAGE);
    }

    @Test
    void refuseUneConversationNonAutoriseeSansInterrogerLeServiceRag() {
        handler.handle(message(999L, "Quelle consommation ?"));

        verify(api).sendMessage(eq(999L), textes.capture());
        assertThat(textes.getValue())
                .contains("Accès non autorisé")
                .contains("999");
        verifyNoInteractions(ragService, typingScheduler);
    }

    @Test
    void refuseAussiLesCommandesDUneConversationNonAutorisee() {
        handler.handle(message(999L, "/start"));

        verify(api, never()).sendMessage(999L, TelegramUpdateHandler.HELP_MESSAGE);
        verifyNoInteractions(ragService);
    }

    @Test
    void presenteUneExcuseSansDetailQuandLeServiceRagEchoue() {
        when(ragService.answer("q")).thenThrow(new IllegalStateException("Ollama arrêté"));

        handler.handle(message(CHAT_AUTORISE, "q"));

        verify(api).sendMessage(CHAT_AUTORISE, TelegramUpdateHandler.ERROR_MESSAGE);
        verify(api, never()).sendMessage(eq(CHAT_AUTORISE), eq("Ollama arrêté"));
        verify(typingTask).cancel(false);
    }

    @Test
    void neFaitJamaisRemonterUneErreurDEnvoiTelegram() {
        when(ragService.answer("q")).thenReturn("réponse");
        doThrow(new TelegramApiException("réseau coupé"))
                .when(api).sendMessage(anyLong(), anyString());

        assertThatCode(() -> handler.handle(message(CHAT_AUTORISE, "q")))
                .doesNotThrowAnyException();

        verify(typingTask).cancel(false);
    }

    @Test
    void confieLaQuestionAUnAutreThreadSansBloquerLAppelant() {
        List<Runnable> taches = new ArrayList<>();
        TelegramUpdateHandler asynchrone = handlerAvec(taches::add);
        when(ragService.answer("q")).thenReturn("réponse");

        asynchrone.handle(message(CHAT_AUTORISE, "q"));

        assertThat(taches).hasSize(1);
        verifyNoInteractions(ragService);

        taches.getFirst().run();

        verify(ragService).answer("q");
        verify(api).sendMessage(CHAT_AUTORISE, "réponse");
    }

    @Test
    void repondQueLeBotEstOccupeQuandLaFileDAttenteEstPleine() {
        Executor sature = tache -> {
            throw new RejectedExecutionException("file pleine");
        };

        handlerAvec(sature).handle(message(CHAT_AUTORISE, "q"));

        verify(api).sendMessage(CHAT_AUTORISE, TelegramUpdateHandler.BUSY_MESSAGE);
        verifyNoInteractions(ragService);
    }

    @Test
    void ignoreUneMiseAJourSansMessage() {
        handler.handle(new TelegramUpdate(1, null));

        verifyNoInteractions(api, ragService);
    }

    @Test
    void ignoreUnMessageSansConversation() {
        handler.handle(new TelegramUpdate(1, new TelegramUpdate.Message(null, "texte")));

        verifyNoInteractions(api, ragService);
    }

    @Test
    void ignoreUnMessageSansTexte() {
        handler.handle(new TelegramUpdate(1, new TelegramUpdate.Message(
                new TelegramUpdate.Chat(CHAT_AUTORISE), null)));

        verifyNoInteractions(api, ragService);
    }

    @Test
    void ignoreUnMessageDontLeTexteEstBlanc() {
        handler.handle(message(CHAT_AUTORISE, "   "));

        verifyNoInteractions(api, ragService);
    }

    private TelegramUpdateHandler handlerAvec(Executor executeur) {
        return new TelegramUpdateHandler(
                api, ragService,
                new TelegramProperties(true, "jeton", Set.of(CHAT_AUTORISE), 4, 50),
                executeur, typingScheduler);
    }

    private static TelegramUpdate message(long chatId, String texte) {
        return new TelegramUpdate(1, new TelegramUpdate.Message(
                new TelegramUpdate.Chat(chatId), texte));
    }
}