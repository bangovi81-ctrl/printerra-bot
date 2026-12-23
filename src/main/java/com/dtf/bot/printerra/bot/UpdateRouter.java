package com.dtf.bot.printerra.bot;

import com.dtf.bot.printerra.config.TelegramBotConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;


@Component
@RequiredArgsConstructor
public class UpdateRouter {

    private final TelegramBotConfig telegramBotConfig;
    private final MessageHandler messageHandler;
    private final CallbackHandler callbackHandler;

    public void route(Update update) {

        if (update.hasCallbackQuery()) {

            CallbackQuery callback = update.getCallbackQuery();

            if (callback.getFrom() == null
                    || callback.getMessage() == null) {
                return;
            }

            Long userId = callback.getFrom().getId();

            if (!telegramBotConfig.isAuthorized(userId)
                    || !callback.getMessage().getChat().isUserChat()) {
                return;
            }

            callbackHandler.handle(callback);

        } else if (update.hasMessage()) {

            Message message = update.getMessage();

            if (message.getFrom() == null) {
                return;
            }

            Long userId = message.getFrom().getId();

            if (!telegramBotConfig.isAuthorized(userId)
                    || !message.getChat().isUserChat()) {
                return;
            }

            messageHandler.handle(message);
        }
    }
}
