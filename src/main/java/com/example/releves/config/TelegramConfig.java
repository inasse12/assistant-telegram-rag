package com.example.releves.config;


import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Configuration
@ConditionalOnProperty(prefix = "app.telegram", name = "enabled", havingValue = "true")
public class TelegramConfig {


    @Bean
    public TelegramClient telegramClient(TelegramProperties properties) {

        if (properties.token() == null || properties.token().isBlank()) {
            throw new IllegalStateException(
                    "Jeton Telegram absent : définissez la variable "
                            + "d'environnement TELEGRAM_BOT_TOKEN."
            );
        }

        return new OkHttpTelegramClient(properties.token());
    }


    @Bean(name = "telegramQuestionExecutor", destroyMethod = "shutdown")
    public ExecutorService telegramQuestionExecutor(TelegramProperties properties) {

        ThreadFactory threads = Thread.ofPlatform()
                .name("telegram-question-", 1)
                .daemon(true)
                .factory();

        return new ThreadPoolExecutor(
                properties.workers(),
                properties.workers(),
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(properties.queueCapacity()),
                threads
        );
    }


    @Bean(name = "telegramTypingScheduler", destroyMethod = "shutdownNow")
    public ScheduledExecutorService telegramTypingScheduler() {

        ThreadFactory threads = Thread.ofPlatform()
                .name("telegram-typing-", 1)
                .daemon(true)
                .factory();

        ScheduledThreadPoolExecutor scheduler =
                new ScheduledThreadPoolExecutor(1, threads);

        scheduler.setRemoveOnCancelPolicy(true);

        return scheduler;
    }
}
