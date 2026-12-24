package com.dtf.bot.printerra.bot.keyboard;

import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

@Component
public final class KeyboardSupport {

    private KeyboardSupport() {
    }

    static InlineKeyboardButton button(
            String text,
            String callbackData
    ) {
        return InlineKeyboardButton.builder()
                .text(text)
                .callbackData(callbackData)
                .build();
    }

    static InlineKeyboardRow row(
            InlineKeyboardButton... buttons
    ) {
        return new InlineKeyboardRow(buttons);
    }

    static InlineKeyboardMarkup keyboard(
            InlineKeyboardRow... rows
    ) {
        var builder = InlineKeyboardMarkup.builder();

        for (InlineKeyboardRow row : rows) {
            builder.keyboardRow(row);
        }

        return builder.build();
    }

    static InlineKeyboardRow cancelRow() {
        return row(
                button("❌ Отменить", "CANCEL")
        );
    }

    public static InlineKeyboardMarkup cancelOnly() {
        return keyboard(cancelRow());
    }
}