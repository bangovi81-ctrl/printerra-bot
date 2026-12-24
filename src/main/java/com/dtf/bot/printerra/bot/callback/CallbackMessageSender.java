package com.dtf.bot.printerra.bot.callback;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

/** Отправка Telegram-сообщений и подтверждение нажатий кнопок. */
@Slf4j
@Component
public class CallbackMessageSender {

    private final TelegramClient telegramClient;

    public CallbackMessageSender(TelegramClient telegramClient) {
        this.telegramClient = telegramClient;
    }

    public void answerCallback(String callbackId) {
        try {
            telegramClient.execute(
                    AnswerCallbackQuery.builder()
                            .callbackQueryId(callbackId)
                            .build()
            );
        } catch (TelegramApiException e) {
            log.warn("Не удалось подтвердить CallbackQuery");
        }
    }

    public void send(
            Long chatId,
            String text,
            InlineKeyboardMarkup keyboard
    ) {
        SendMessage message = SendMessage.builder()
                .chatId(chatId.toString())
                .text(text)
                .replyMarkup(keyboard)
                .build();

        try {
            telegramClient.execute(message);
        } catch (TelegramApiException e) {
            log.warn("Не удалось отправить сообщение");
        }
    }
}
