package com.example.releves.telegram.polling;


import com.example.releves.telegram.handler.TelegramUpdateHandler;
import com.example.releves.telegram.model.TelegramUpdate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;

@Component
@ConditionalOnProperty(prefix = "app.telegram", name = "enabled", havingValue = "true")
public class TelegramBotConsumer implements LongPollingSingleThreadUpdateConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(TelegramBotConsumer.class);

    private final TelegramUpdateHandler handler;

    public TelegramBotConsumer(TelegramUpdateHandler handler) {
        this.handler = handler;
    }

    @Override
    public void consume(Update update) {

        try {

            handler.handle(toModel(update));

        } catch (RuntimeException e) {

            log.error("Échec du traitement de la mise à jour {}",
                    update.getUpdateId(), e);
        }
    }

    static TelegramUpdate toModel(Update update) {

        if (!update.hasMessage()) {
            return new TelegramUpdate(update.getUpdateId(), null);
        }

        Message message = update.getMessage();

        return new TelegramUpdate(
                update.getUpdateId(),
                new TelegramUpdate.Message(
                        new TelegramUpdate.Chat(message.getChatId()),
                        message.hasText() ? message.getText() : null
                )
        );
    }
}
