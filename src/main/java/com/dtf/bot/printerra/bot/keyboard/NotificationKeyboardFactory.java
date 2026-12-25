package com.dtf.bot.printerra.bot.keyboard;

import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import java.util.UUID;

import static com.dtf.bot.printerra.bot.keyboard.KeyboardSupport.*;

@Component
public class NotificationKeyboardFactory {
    public InlineKeyboardMarkup newOrder(Integer orderId, UUID notificationKey) {
        return keyboard(row(button("🛠 В процессе",
                "TAKE_ORDER:" + orderId + ":" + notificationKey)));
    }
}
