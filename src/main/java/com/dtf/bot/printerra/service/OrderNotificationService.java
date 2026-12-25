package com.dtf.bot.printerra.service;

import com.dtf.bot.printerra.bot.keyboard.NotificationKeyboardFactory;
import com.dtf.bot.printerra.event.OrderCreatedEvent;
import com.dtf.bot.printerra.event.OrderClosedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderNotificationService {
    private final TelegramClient telegramClient;
    private final NotificationKeyboardFactory keyboardFactory;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderCreated(OrderCreatedEvent event) {
        try {
            String text = """
                    🆕 Новый заказ №%d
                    Статус: Открыто
                    Пункт выдачи: %s
                    Описание: %s

                    Нажмите «В процессе», чтобы принять заказ.
                    Файлы доступны через «Найти заказ» по его ID.
                    """.formatted(event.orderId(), event.pickupPoint(),
                    shorten(event.description()));
            send(event.executorTelegramId(), text,
                    keyboardFactory.newOrder(event.orderId(), event.notificationKey()));
        } catch (TelegramApiException | RuntimeException e) {
            log.warn("Не доставлено уведомление о создании заказа №{}: {}",
                    event.orderId(), e.getClass().getSimpleName());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderClosed(OrderClosedEvent event) {
        try {
            String text = """
                    ✅ Заказ №%d закрыт
                    Исполнитель завершил работу над заказом.
                    Статус: Закрыто
                    Пункт выдачи: %s
                    """.formatted(event.orderId(), event.pickupPoint());
            send(event.creatorTelegramId(), text, null);
        } catch (TelegramApiException | RuntimeException e) {
            log.warn("Не доставлено уведомление о закрытии заказа №{}: {}",
                    event.orderId(), e.getClass().getSimpleName());
        }
    }

    private void send(Long recipient, String text, InlineKeyboardMarkup keyboard)
            throws TelegramApiException {
        telegramClient.execute(SendMessage.builder()
                .chatId(recipient.toString())
                .text(text)
                .replyMarkup(keyboard)
                .build());
    }

    private String shorten(String description) {
        if (description == null) return "";
        int count = description.codePointCount(0, description.length());
        if (count <= 1000) return description;
        return description.substring(0, description.offsetByCodePoints(0, 1000)) + "…";
    }
}
