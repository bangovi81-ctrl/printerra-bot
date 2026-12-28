package com.dtf.bot.printerra.authorization.model;

public record TelegramUser(
        Long telegramId,
        String firstName,
        String lastName,
        String username
) {}
