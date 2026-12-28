package com.dtf.bot.printerra.notifications.telegram;

import com.dtf.bot.printerra.notifications.api.OrderCallbackApi;
import com.dtf.bot.printerra.notifications.dto.CallbackResult;
import com.dtf.bot.printerra.notifications.model.CallbackAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

public class TelegramCallbackHandler {
    private static final Logger log = LoggerFactory.getLogger(TelegramCallbackHandler.class);
    private final OrderCallbackApi callbacks;
    private final TelegramClient client;

    public TelegramCallbackHandler(OrderCallbackApi callbacks, TelegramClient client) {
        this.callbacks = callbacks;
        this.client = client;
    }

    public void handle(CallbackQuery query) {
        if (query == null || query.getId() == null) return;
        CallbackResult result;
        try {
            Long actor = query.getFrom() == null ? null : query.getFrom().getId();
            Long chatId = query.getMessage() == null ? null : query.getMessage().getChatId();
            result = callbacks.handle(new CallbackAction(query.getData(), actor, chatId));
        } catch (RuntimeException ex) {
            log.warn("Order callback processing failed");
            result = new CallbackResult("Не удалось подтвердить статус. Попробуйте ещё раз.", true);
        }

        try {
            client.execute(AnswerCallbackQuery.builder()
                    .callbackQueryId(query.getId()).text(result.text()).showAlert(result.alert()).build());
        } catch (TelegramApiException | RuntimeException ex) {
            log.warn("Telegram callback answer was not delivered");
        }
    }
}
