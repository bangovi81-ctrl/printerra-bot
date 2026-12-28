package com.dtf.bot.printerra.notifications.telegram;

import com.dtf.bot.printerra.notifications.exception.TelegramDeliveryException;
import com.dtf.bot.printerra.notifications.model.OutgoingNotification;
import com.dtf.bot.printerra.notifications.spi.TelegramNotificationPort;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.exceptions.TelegramApiRequestException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

public class TelegramNotificationAdapter implements TelegramNotificationPort {
    private final TelegramClient client;
    private final NotificationKeyboardFactory keyboardFactory;

    public TelegramNotificationAdapter(TelegramClient client, NotificationKeyboardFactory keyboardFactory) {
        this.client = client;
        this.keyboardFactory = keyboardFactory;
    }

    @Override
    public int send(OutgoingNotification message) {
        var builder = SendMessage.builder().chatId(message.chatId().toString()).text(message.text());
        if (message.callbackData() != null) {
            builder.replyMarkup(keyboardFactory.create(message));
        }
        try {
            var sent = client.execute(builder.build());
            if (sent == null || sent.getMessageId() == null || sent.getMessageId() <= 0) {
                throw new TelegramDeliveryException("INVALID_TELEGRAM_REPLY", true, 0);
            }
            return sent.getMessageId();
        } catch (TelegramApiRequestException ex) {
            Integer code = ex.getErrorCode();
            if (code == null) throw new TelegramDeliveryException("TELEGRAM_REQUEST_ERROR", true, 0);
            if (code == 429) {
                var parameters = ex.getParameters();
                long retryAfter = parameters == null || parameters.getRetryAfter() == null
                        ? 10 : Math.max(1, parameters.getRetryAfter());
                throw new TelegramDeliveryException("TELEGRAM_429", true, retryAfter);
            }
            // Blocked bot, invalid chat, token or message: do not retry indefinitely.
            boolean retryable = code >= 500 || code == 408;
            throw new TelegramDeliveryException("TELEGRAM_" + code, retryable, 0);
        } catch (TelegramApiException ex) {
            // Never log the raw exception: the request may contain the bot token.
            throw new TelegramDeliveryException("TELEGRAM_TRANSPORT_ERROR", true, 0);
        }
    }
}
