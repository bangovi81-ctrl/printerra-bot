package com.dtf.bot.printerra.notifications.service;

import com.dtf.bot.printerra.notifications.dto.OrderEventRequest;
import com.dtf.bot.printerra.notifications.enums.*;
import com.dtf.bot.printerra.notifications.exception.*;
import com.dtf.bot.printerra.notifications.mapper.NotificationMapper;
import com.dtf.bot.printerra.notifications.model.*;
import com.dtf.bot.printerra.notifications.spi.*;
import com.dtf.bot.printerra.notifications.validation.NotificationValidator;

import java.time.*;
import java.util.*;

public final class NotificationSmokeChecks {
    private static final Instant NOW = Instant.parse("2026-12-28T10:00:00Z");

    public static void main(String[] args) {
        runAll();
        System.out.println("Notifications core smoke checks passed");
    }

    public static void runAll() {
        var db = new FakeRepository();
        var clock = new TestClock(NOW);
        var api = new NotificationService(db, new NotificationValidator(), new NotificationMapper(), clock);
        UUID created = UUID.randomUUID();
        var request = new OrderEventRequest(created, 12345, NotificationType.ORDER_CREATED, 101L);
        check(api.enqueue(request).status() == DeliveryStatus.PENDING, "New event is pending");
        check(api.enqueue(request).eventId().equals(created) && db.rows.size() == 1, "Idempotent reception");
        expect(NotificationConflictException.class,
                () -> api.enqueue(new OrderEventRequest(created, 12346, NotificationType.ORDER_CREATED, 101L)));
        expect(InvalidNotificationException.class,
                () -> api.enqueue(new OrderEventRequest(UUID.randomUUID(), 1234, NotificationType.ORDER_CREATED, 101L)));
        expect(InvalidNotificationException.class,
                () -> api.enqueue(new OrderEventRequest(UUID.randomUUID(), 12345, NotificationType.ORDER_CREATED, null)));
        expect(NotificationNotFoundException.class, () -> api.get(UUID.randomUUID()));

        var telegram = new FakeTelegram();
        var delivery = new NotificationDeliveryService(db, telegram, new NotificationMessageFactory(), clock,
                3, Duration.ofMinutes(2));
        telegram.error = new TelegramDeliveryException("TELEGRAM_429", true, 50);
        check(delivery.deliverNext(), "First attempt");
        check(api.get(created).status() == DeliveryStatus.PENDING, "Retry pending");
        check(api.get(created).nextAttemptAt().equals(NOW.plusSeconds(50)), "Telegram retry_after honored");
        check(api.get(created).attempts() == 1, "Attempt recorded");
        check(!delivery.deliverNext(), "Retry not due yet");

        clock.now = NOW.plusSeconds(50);
        telegram.error = null;
        check(delivery.deliverNext(), "Retry delivered");
        check(api.get(created).status() == DeliveryStatus.SENT && api.get(created).telegramMessageId() == 77,
                "Sent status/message id");
        var message = telegram.last;
        check(message.chatId() == 101L && "În lucru".equals(message.buttonText()), "Executor gets start button");
        check(message.text().contains("Comandă nouă #12345") && message.text().contains("Stare: Deschisă"), "Romanian creation message");
        check(("START:" + created).equals(message.callbackData()) && message.callbackData().length() <= 64,
                "Stable Telegram callback data");

        var orders = new FakeOrders();
        var callbacks = new OrderCallbackService(db, orders);
        check(callbacks.handle(new CallbackAction(message.callbackData(), 444L, 444L)).alert(),
                "Wrong executor blocked");
        check(callbacks.handle(new CallbackAction(message.callbackData(), 101L, -100L)).alert(),
                "Group callback blocked");
        check(callbacks.handle(new CallbackAction("START:bad", 101L, 101L)).alert(), "Invalid callback blocked");
        check(orders.calls == 0, "Forbidden calls never reach Orders");
        var started = callbacks.handle(new CallbackAction(message.callbackData(), 101L, 101L));
        check(!started.alert() && started.text().equals("Comanda #12345 este în lucru"),
                "Assigned executor invoked Orders; Romanian acknowledgment");
        check(orders.calls == 1 && orders.eventId.equals(created) && orders.orderId == 12345,
                "Real event identity passed to Orders");
        orders.result = StartOrderResult.CONFLICT;
        check(callbacks.handle(new CallbackAction(message.callbackData(), 101L, 101L)).alert(),
                "Conflicting order transition not reported as successful");

        UUID closed = UUID.randomUUID();
        api.enqueue(new OrderEventRequest(closed, 12345, NotificationType.ORDER_CLOSED, 202L));
        check(delivery.deliverNext(), "Closed notification delivered");
        check(telegram.last.chatId() == 202L && telegram.last.buttonText() == null
                && telegram.last.callbackData() == null, "Creator gets closed notification without button");
        check(telegram.last.text().contains("Comanda #12345 este gata!") && telegram.last.text().contains("Stare: Închisă"), "Romanian closure message");
        check(callbacks.handle(new CallbackAction("START:" + closed, 202L, 202L)).alert(),
                "Closed events cannot start orders");

        UUID permanent = UUID.randomUUID();
        api.enqueue(new OrderEventRequest(permanent, 12346, NotificationType.ORDER_CLOSED, 202L));
        telegram.error = new TelegramDeliveryException("TELEGRAM_403", false, 0);
        delivery.deliverNext();
        check(api.get(permanent).status() == DeliveryStatus.FAILED, "Permanent failure terminal");

        UUID exhausted = UUID.randomUUID();
        api.enqueue(new OrderEventRequest(exhausted, 12347, NotificationType.ORDER_CREATED, 101L));
        telegram.error = new TelegramDeliveryException("TELEGRAM_TRANSPORT_ERROR", true, 0);
        delivery.deliverNext();
        clock.now = clock.now.plusSeconds(10);
        delivery.deliverNext();
        clock.now = clock.now.plusSeconds(20);
        delivery.deliverNext();
        check(api.get(exhausted).status() == DeliveryStatus.FAILED && api.get(exhausted).attempts() == 3,
                "Bounded retries");
    }

    private static final class TestClock extends Clock {
        Instant now;
        TestClock(Instant now) { this.now = now; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    private static final class FakeOrders implements OrdersPort {
        int calls;
        UUID eventId;
        int orderId;
        StartOrderResult result = StartOrderResult.STARTED;
        public StartOrderResult startOrder(int orderId, UUID eventId, Long actor) {
            calls++;
            this.eventId = eventId;
            this.orderId = orderId;
            check(actor.equals(101L), "Only assigned actor reaches Orders");
            return result;
        }
    }

    private static final class FakeTelegram implements TelegramNotificationPort {
        OutgoingNotification last;
        TelegramDeliveryException error;
        public int send(OutgoingNotification message) {
            last = message;
            if (error != null) throw error;
            return 77;
        }
    }

    private static final class FakeRepository implements NotificationRepositoryPort {
        final Map<UUID, NotificationRecord> rows = new LinkedHashMap<>();
        final Map<UUID, UUID> leases = new HashMap<>();

        public NotificationRecord enqueue(NotificationEvent e, Instant now) {
            return rows.computeIfAbsent(e.eventId(), id ->
                    new NotificationRecord(e, DeliveryStatus.PENDING, 0, now, now, null, null, null));
        }
        public Optional<NotificationRecord> findById(UUID id) { return Optional.ofNullable(rows.get(id)); }
        public Optional<DeliveryClaim> claimNext(Instant now, Instant leaseUntil, int max) {
            var next = rows.values().stream().filter(r -> r.status() == DeliveryStatus.PENDING
                    && r.attempts() < max && !r.nextAttemptAt().isAfter(now)).findFirst();
            if (next.isEmpty()) return Optional.empty();
            var r = next.get();
            UUID lease = UUID.randomUUID();
            UUID id = r.event().eventId();
            leases.put(id, lease);
            rows.put(id, new NotificationRecord(r.event(), DeliveryStatus.SENDING, r.attempts()+1,
                    r.createdAt(), r.nextAttemptAt(), null, null, r.errorCode()));
            return Optional.of(new DeliveryClaim(r.event(), lease, r.attempts()+1));
        }
        public boolean markSent(DeliveryClaim c, int messageId, Instant now) {
            return complete(c, DeliveryStatus.SENT, null, now, messageId, null);
        }
        public boolean markFailed(DeliveryClaim c, String code, Instant now) {
            return complete(c, DeliveryStatus.FAILED, null, null, null, code);
        }
        public boolean reschedule(DeliveryClaim c, String code, Instant next) {
            return complete(c, DeliveryStatus.PENDING, next, null, null, code);
        }
        private boolean complete(DeliveryClaim c, DeliveryStatus status, Instant next, Instant sent, Integer messageId, String code) {
            UUID id = c.event().eventId();
            if (!c.leaseToken().equals(leases.remove(id))) return false;
            var r = rows.get(id);
            rows.put(id, new NotificationRecord(r.event(), status, r.attempts(), r.createdAt(), next, sent, messageId, code));
            return true;
        }
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
    private static void expect(Class<? extends RuntimeException> type, Runnable call) {
        try { call.run(); }
        catch (RuntimeException ex) {
            if (type.isInstance(ex)) return;
            throw new AssertionError("Unexpected exception", ex);
        }
        throw new AssertionError("Expected " + type.getName());
    }
}
