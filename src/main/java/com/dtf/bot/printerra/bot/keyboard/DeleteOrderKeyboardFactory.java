package com.dtf.bot.printerra.bot.keyboard;

import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

import static com.dtf.bot.printerra.bot.keyboard.KeyboardSupport.*;

@Component
public class DeleteOrderKeyboardFactory {

    public InlineKeyboardMarkup confirmDelete(Integer orderId) {

        return keyboard(

                row(
                        button(
                                "🗑 Подтвердить удаление",
                                "CONFIRM_DELETE:" + orderId
                        )
                ),

                cancelRow()
        );
    }
}