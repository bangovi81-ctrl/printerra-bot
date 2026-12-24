package com.dtf.bot.printerra.bot.message;

import com.dtf.bot.printerra.dto.OrderDraft;
import com.dtf.bot.printerra.enums.BotState;
import com.dtf.bot.printerra.session.UserSession;

/** Общие сообщения для переходов формы из callback и message. */
public final class CreateOrderPrompts {
    private CreateOrderPrompts() {}

    public static String nextFileOrPhone(UserSession session) {
        if (session.getState() == BotState.WAITING_PHONE) {
            return "Введите номер телефона клиента:";
        }
        OrderDraft draft = session.getOrderDraft();
        return "Пришлите файл " + (draft.getImages().size() + 1) + " из "
                + draft.getExpectedFileCount()
                + " как документ Telegram. Отправляйте файлы по одному, не альбомом.";
    }
}
