package com.example.releves.telegram.client;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TelegramApiExceptionTest {

    @Test
    void estUneExceptionNonControleeQuiPorteSonMessage() {
        TelegramApiException exception = new TelegramApiException("envoi impossible");

        assertThat(exception).isInstanceOf(RuntimeException.class);
        assertThat(exception).hasMessage("envoi impossible");
    }
}