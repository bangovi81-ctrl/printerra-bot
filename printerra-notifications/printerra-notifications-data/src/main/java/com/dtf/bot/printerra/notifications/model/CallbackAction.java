package com.dtf.bot.printerra.notifications.model;

/** Input comes exclusively from the Telegram update consumer. */
public record CallbackAction(String callbackData, Long actorTelegramId, Long chatId) {}
