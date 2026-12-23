package com.dtf.bot.printerra.bot;

import com.dtf.bot.printerra.config.TelegramBotConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.objects.Update;

@Slf4j
@Component
@RequiredArgsConstructor
public class DtfTelegramBot implements
        SpringLongPollingBot,
        LongPollingSingleThreadUpdateConsumer {

    private final TelegramBotConfig telegramBotConfig;
    private final UpdateRouter updateRouter;

    @Override
    public String getBotToken() {

        return telegramBotConfig.getToken();
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {

        return this;
    }

    @Override
    public void consume(Update update) {

        try {

            updateRouter.route(update);

        } catch (RuntimeException e) {

            log.error(
                    "Ошибка обработки обновления {}: {}",
                    update.getUpdateId(),
                    e.getClass().getSimpleName()
            );
        }
    }
}
