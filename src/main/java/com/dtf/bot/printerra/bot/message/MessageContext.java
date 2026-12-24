package com.dtf.bot.printerra.bot.message;

import com.dtf.bot.printerra.session.UserSession;
import org.telegram.telegrambots.meta.api.objects.message.Message;

/** Данные одного входящего сообщения. */
public record MessageContext(
        Message message,
        Long userId,
        Long chatId,
        UserSession session
) {
}
