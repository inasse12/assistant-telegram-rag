package com.example.releves.telegram.client;

import com.example.releves.config.TelegramProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TelegramClientApiTest {

    private static final String JETON = "123456:SECRET";

    @Mock
    private TelegramClient client;

    private TelegramClientApi api(String jeton) {
        return new TelegramClientApi(
                client, new TelegramProperties(true, jeton, Set.of(), 4, 50));
    }

    @Test
    void envoieUnMessageEnTexteBrutDansLaBonneConversation() throws Exception {
        api(JETON).sendMessage(100L, "Bonjour *monde*");

        ArgumentCaptor<SendMessage> message = ArgumentCaptor.forClass(SendMessage.class);
        verify(client).execute(message.capture());
        assertThat(message.getValue().getChatId()).isEqualTo("100");
        assertThat(message.getValue().getText()).isEqualTo("Bonjour *monde*");
        assertThat(message.getValue().getParseMode()).isNull();
    }

    @Test
    void envoieLIndicateurDeSaisieDansLaBonneConversation() throws Exception {
        api(JETON).sendTyping(100L);

        ArgumentCaptor<SendChatAction> action =
                ArgumentCaptor.forClass(SendChatAction.class);
        verify(client).execute(action.capture());
        assertThat(action.getValue().getChatId()).isEqualTo("100");
        assertThat(action.getValue().getAction()).isEqualTo("typing");
    }

    @Test
    void masqueLeJetonDansLeMessageDErreurEtNeGardePasLaCauseOriginale()
            throws Exception {
        doThrow(new org.telegram.telegrambots.meta.exceptions.TelegramApiException(
                "Erreur 401 sur https://api.telegram.org/bot" + JETON + "/sendMessage"))
                .when(client).execute(any(SendMessage.class));

        assertThatThrownBy(() -> api(JETON).sendMessage(100L, "texte"))
                .isInstanceOf(TelegramApiException.class)
                .hasMessageContaining("bot***/sendMessage")
                .hasMessageNotContaining(JETON)
                .hasNoCause();
    }

    @Test
    void masqueAussiLeJetonLorsDeLEnvoiDeLIndicateurDeSaisie() throws Exception {
        doThrow(new org.telegram.telegrambots.meta.exceptions.TelegramApiException(
                "bot" + JETON + " injoignable"))
                .when(client).execute(any(SendChatAction.class));

        assertThatThrownBy(() -> api(JETON).sendTyping(100L))
                .isInstanceOf(TelegramApiException.class)
                .hasMessageNotContaining(JETON)
                .hasNoCause();
    }

    @Test
    void conserveLeMessageTelQuelQuandLeJetonEstVide() throws Exception {
        doThrow(new org.telegram.telegrambots.meta.exceptions.TelegramApiException("panne"))
                .when(client).execute(any(SendMessage.class));

        assertThatThrownBy(() -> api("").sendMessage(100L, "texte"))
                .isInstanceOf(TelegramApiException.class)
                .hasMessage("panne");
    }

    @Test
    void conserveLeMessageTelQuelQuandLeJetonEstNull() throws Exception {
        doThrow(new org.telegram.telegrambots.meta.exceptions.TelegramApiException("panne"))
                .when(client).execute(any(SendMessage.class));

        assertThatThrownBy(() -> api(null).sendMessage(100L, "texte"))
                .isInstanceOf(TelegramApiException.class)
                .hasMessage("panne");
    }
}