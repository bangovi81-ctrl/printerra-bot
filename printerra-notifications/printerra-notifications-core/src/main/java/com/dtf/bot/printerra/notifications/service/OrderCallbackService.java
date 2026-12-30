package com.dtf.bot.printerra.notifications.service;

import com.dtf.bot.printerra.notifications.api.OrderCallbackApi;
import com.dtf.bot.printerra.notifications.dto.CallbackResult;
import com.dtf.bot.printerra.notifications.enums.NotificationType;
import com.dtf.bot.printerra.notifications.model.CallbackAction;
import com.dtf.bot.printerra.notifications.spi.NotificationRepositoryPort;
import com.dtf.bot.printerra.notifications.spi.OrdersPort;
import java.util.UUID;

public class OrderCallbackService implements OrderCallbackApi {
    private final NotificationRepositoryPort repository;
    private final OrdersPort orders;

    public OrderCallbackService(NotificationRepositoryPort repository, OrdersPort orders) {
        this.repository = repository;
        this.orders = orders;
    }

    @Override
    public CallbackResult handle(CallbackAction action) {
        if (action == null || action.actorTelegramId() == null || action.actorTelegramId() <= 0
                || !action.actorTelegramId().equals(action.chatId()) || action.callbackData() == null
                || !action.callbackData().startsWith(NotificationMessageFactory.START_PREFIX)) {
            return denied();
        }
        String rawId = action.callbackData().substring(NotificationMessageFactory.START_PREFIX.length());
        if (!rawId.matches("[0-9a-fA-F]{8}-(?:[0-9a-fA-F]{4}-){3}[0-9a-fA-F]{12}")) return denied();
        UUID eventId = UUID.fromString(rawId);
        var stored = repository.findById(eventId);
        if (stored.isEmpty()) return denied();
        var event = stored.get().event();
        if (event.type() != NotificationType.ORDER_CREATED
                || !event.recipientTelegramId().equals(action.actorTelegramId())) return denied();

        // Orders must independently check assignment, current role and creation event.
        return switch (orders.startOrder(event.orderId(), event.eventId(), action.actorTelegramId())) {
            case STARTED -> new CallbackResult("Comanda #" + event.orderId() + " este în lucru", false);
            case DENIED -> denied();
            case NOT_FOUND -> new CallbackResult("Comanda nu a fost găsită", true);
            case CONFLICT -> new CallbackResult("Starea comenzii s-a modificat deja. Actualizează lista.", true);
            case RETRY -> new CallbackResult("Nu s-a putut confirma starea. Încearcă din nou.", true);
        };
    }

    private CallbackResult denied() {
        return new CallbackResult("Buton indisponibil", true);
    }
}
