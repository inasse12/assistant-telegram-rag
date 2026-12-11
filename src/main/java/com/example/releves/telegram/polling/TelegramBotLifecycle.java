package com.example.releves.telegram.polling;


import com.example.releves.config.TelegramProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;

@Component
@ConditionalOnProperty(prefix = "app.telegram", name = "enabled", havingValue = "true")
public class TelegramBotLifecycle implements SmartLifecycle {

    private static final Logger log =
            LoggerFactory.getLogger(TelegramBotLifecycle.class);

    private final TelegramProperties properties;

    private final TelegramBotConsumer consumer;

    private TelegramBotsLongPollingApplication application;

    private volatile boolean running;

    public TelegramBotLifecycle(
            TelegramProperties properties,
            TelegramBotConsumer consumer
    ) {

        this.properties = properties;
        this.consumer = consumer;
    }

    @Override
    public synchronized void start() {

        if (running) {
            return;
        }

        try {

            application = new TelegramBotsLongPollingApplication();

            application.registerBot(properties.token(), consumer);

            running = true;

            log.info("Bot Telegram démarré : {} conversation(s) autorisée(s)",
                    properties.allowedChatIds().size());

        } catch (org.telegram.telegrambots.meta.exceptions.TelegramApiException e) {

            // Sans la cause d'origine : elle peut contenir le jeton.
            throw new IllegalStateException(
                    "Impossible de démarrer le long polling Telegram : "
                            + String.valueOf(e.getMessage())
                            .replace(properties.token(), "***")
            );
        }
    }

    @Override
    public synchronized void stop() {

        running = false;

        if (application == null) {
            return;
        }

        try {

            application.close();

            log.info("Bot Telegram arrêté");

        } catch (Exception e) {

            log.warn("Arrêt du bot Telegram incomplet : {}", e.getMessage());
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }
}
