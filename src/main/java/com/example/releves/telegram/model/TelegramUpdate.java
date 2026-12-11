package com.example.releves.telegram.model;

public record TelegramUpdate(long updateId, Message message) {

    public record Message(Chat chat, String text) {
    }

    public record Chat(long id) {
    }
}