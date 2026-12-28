package com.dtf.bot.printerra.notifications.telegram;

import com.dtf.bot.printerra.notifications.model.OutgoingNotification;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

public class NotificationKeyboardFactory {
    public InlineKeyboardMarkup create(OutgoingNotification message) {
        var button = InlineKeyboardButton.builder()
                .text(message.buttonText()).callbackData(message.callbackData()).build();
        return InlineKeyboardMarkup.builder().keyboardRow(new InlineKeyboardRow(button)).build();
    }
}
