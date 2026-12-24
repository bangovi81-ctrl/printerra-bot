package com.dtf.bot.printerra.bot.message;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

/** Отправка текста и клавиатур, включая разбиение длинных сообщений. */
@Slf4j
@Component
public class MessageSender {

    private final TelegramClient telegramClient;

    public MessageSender(TelegramClient telegramClient) {
        this.telegramClient = telegramClient;
    }

    public void send(
            Long chatId,
            String text,
            InlineKeyboardMarkup keyboard) {

        try {

            int offset = 0;

            while (offset < text.length()) {

                int end = Math.min(
                        offset + 3500, text.length()
                );

                if (end < text.length()
                        && Character.isHighSurrogate(
                        text.charAt(end - 1))) {
                    end--;
                }

                boolean lastPart = end == text.length();

                SendMessage message = SendMessage.builder()
                        .chatId(chatId.toString())
                        .text(text.substring(offset, end))
                        .replyMarkup(lastPart ? keyboard : null)
                        .build();

                telegramClient.execute(message);

                offset = end;
            }

        } catch (TelegramApiException e) {

            log.warn("Не удалось отправить сообщение");
        }
    }
}
