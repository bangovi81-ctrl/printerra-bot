package com.dtf.bot.printerra.bot.callback;

import com.dtf.bot.printerra.enums.BotState;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import com.dtf.bot.printerra.session.UserSession;

import java.util.List;
import java.util.Objects;

/** Данные одного входящего CallbackQuery. */
public record CallbackContext(
        Long userId,
        Long chatId,
        UserSession session,
        List<String> parts
) {

    public CallbackContext {
        parts = List.copyOf(parts);
    }

    public String action() {
        return parts.getFirst();
    }

    public String argument(int index) {
        if (index < 0 || index >= parts.size()
                || parts.get(index).isBlank()) {
            throw new IllegalArgumentException(
                    "Отсутствует параметр кнопки"
            );
        }
        return parts.get(index);
    }

    public void requireState(BotState expected) {
        if (session.getState() != expected) {
            throw new InvalidOrderException(
                    "Данная кнопка сейчас недоступна"
            );
        }
    }

    public boolean isPrivateChat() {
        return !Objects.equals(userId, chatId);
    }
}
