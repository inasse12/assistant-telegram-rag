package com.example.releves.telegram.client;

public interface TelegramApi {

    void sendMessage(long chatId, String text);

    void sendTyping(long chatId);
}
