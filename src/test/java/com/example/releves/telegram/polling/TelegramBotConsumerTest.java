package com.example.releves.telegram.polling;

import com.example.releves.telegram.handler.TelegramUpdateHandler;
import com.example.releves.telegram.model.TelegramUpdate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TelegramBotConsumerTest {

    @Mock
    private TelegramUpdateHandler handler;

    @Test
    void convertitUneMiseAJourAvecUnMessageTexte() {
        Update update = miseAJour(7, 100L, "Bonjour");

        TelegramUpdate modele = TelegramBotConsumer.toModel(update);

        assertThat(modele.updateId()).isEqualTo(7);
        assertThat(modele.message().chat().id()).isEqualTo(100L);
        assertThat(modele.message().text()).isEqualTo("Bonjour");
    }

    @Test
    void conserveUnTexteNulQuandLeMessageNEnContientPas() {
        Update update = miseAJour(8, 100L, null);

        TelegramUpdate modele = TelegramBotConsumer.toModel(update);

        assertThat(modele.message()).isNotNull();
        assertThat(modele.message().text()).isNull();
    }

    @Test
    void convertitUneMiseAJourSansMessageEnMessageAbsent() {
        Update update = mock(Update.class);
        when(update.hasMessage()).thenReturn(false);
        when(update.getUpdateId()).thenReturn(9);

        TelegramUpdate modele = TelegramBotConsumer.toModel(update);

        assertThat(modele.updateId()).isEqualTo(9);
        assertThat(modele.message()).isNull();
    }

    @Test
    void transmetLaMiseAJourConvertieAuGestionnaire() {
        new TelegramBotConsumer(handler).consume(miseAJour(7, 100L, "Bonjour"));

        ArgumentCaptor<TelegramUpdate> recu = ArgumentCaptor.forClass(TelegramUpdate.class);
        verify(handler).handle(recu.capture());
        assertThat(recu.getValue().message().text()).isEqualTo("Bonjour");
    }

    @Test
    void neFaitJamaisRemonterUneErreurDuGestionnaire() {
        doThrow(new IllegalStateException("panne")).when(handler)
                .handle(any(TelegramUpdate.class));

        assertThatCode(() -> new TelegramBotConsumer(handler)
                .consume(miseAJour(7, 100L, "Bonjour")))
                .doesNotThrowAnyException();
    }

    private static Update miseAJour(int id, long chatId, String texte) {
        Message message = mock(Message.class);
        when(message.getChatId()).thenReturn(chatId);
        when(message.hasText()).thenReturn(texte != null);
        if (texte != null) {
            when(message.getText()).thenReturn(texte);
        }

        Update update = mock(Update.class);
        when(update.hasMessage()).thenReturn(true);
        when(update.getMessage()).thenReturn(message);
        when(update.getUpdateId()).thenReturn(id);
        return update;
    }
}