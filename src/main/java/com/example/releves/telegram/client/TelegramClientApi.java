package com.example.releves.telegram.client;


import com.example.releves.config.TelegramProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.generics.TelegramClient;

@Component
@ConditionalOnProperty(prefix = "app.telegram", name = "enabled", havingValue = "true")
public class TelegramClientApi implements TelegramApi {

    @FunctionalInterface
    private interface Call {
        void run() throws org.telegram.telegrambots.meta.exceptions.TelegramApiException;
    }

    private final TelegramClient client;

    private final String token;

    public TelegramClientApi(
            TelegramClient client,
            TelegramProperties properties
    ) {

        this.client = client;
        this.token = properties.token();
    }

    @Override
    public void sendMessage(long chatId, String text) {


        SendMessage message = SendMessage.builder()
                .chatId(chatId)
                .text(text)
                .build();

        run(() -> client.execute(message));
    }

    @Override
    public void sendTyping(long chatId) {

        SendChatAction action = SendChatAction.builder()
                .chatId(chatId)
                .action(ActionType.TYPING.toString())
                .build();

        run(() -> client.execute(action));
    }


    private void run(Call call) {

        try {

            call.run();

        } catch (org.telegram.telegrambots.meta.exceptions.TelegramApiException e) {

            String message = String.valueOf(e.getMessage());

            if (token != null && !token.isBlank()) {
                message = message.replace(token, "***");
            }

            throw new TelegramApiException(message);
        }
    }
}
