package com.dtf.bot.printerra.notifications.telegram;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

/** The only receiver of updates for this Telegram bot token. */
public class NotificationsBot implements SpringLongPollingBot {
    private static final Logger log = LoggerFactory.getLogger(NotificationsBot.class);

    private final String botToken;
    private final TelegramCallbackHandler callbacks;
    private final TelegramClient client;

    public NotificationsBot(String botToken, TelegramCallbackHandler callbacks, TelegramClient client) {
        this.botToken = botToken;
        this.callbacks = callbacks;
        this.client = client;
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {
        // Synchronous consumer (no static or unbounded executor).
        return updates -> updates.forEach(this::consume);
    }

    private void consume(Update update) {
        try {
            if (update.hasCallbackQuery()) {
                callbacks.handle(update.getCallbackQuery());
            } else if (update.hasMessage() && update.getMessage().hasText()) {
                var message = update.getMessage();
                Long actor = message.getFrom() == null ? null : message.getFrom().getId();
                String text = message.getText();
                if (actor != null && actor > 0 && actor.equals(message.getChatId())
                        && ("/start".equals(text) || text.startsWith("/start "))) {
                    // Generic message: no private data or privilege is granted by /start.
                    client.execute(SendMessage.builder().chatId(actor.toString())
                            .text("Printerra. Notificările despre comenzile tale vor fi trimise în acest chat.").build());
                }
            }
        } catch (TelegramApiException | RuntimeException ex) {
            log.warn("Telegram update processing failed");
        }
    }
}
