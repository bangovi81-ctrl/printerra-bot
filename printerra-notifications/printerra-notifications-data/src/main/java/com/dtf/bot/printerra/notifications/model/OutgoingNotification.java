package com.dtf.bot.printerra.notifications.model;

/** Both button fields are null when no button is needed. */
public record OutgoingNotification(Long chatId, String text, String buttonText, String callbackData) {}
