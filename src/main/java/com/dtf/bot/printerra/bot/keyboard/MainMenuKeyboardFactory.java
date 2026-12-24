package com.dtf.bot.printerra.bot.keyboard;

import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

import static com.dtf.bot.printerra.bot.keyboard.KeyboardSupport.*;

@Component
public class MainMenuKeyboardFactory {

    public InlineKeyboardMarkup mainMenu() {

        return keyboard(

                row(
                        button("➕ Создать заказ", "CREATE")
                ),

                row(
                        button("🔍 Найти заказ", "READ")
                ),

                row(
                        button("📋 Вывести заказы", "ORDERS_MENU")
                ),

                row(
                        button("✏️ Редактировать", "UPDATE"),
                        button("🗑 Удалить", "DELETE")
                )
        );
    }
}