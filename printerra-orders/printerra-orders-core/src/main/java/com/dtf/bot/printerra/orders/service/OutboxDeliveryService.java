package com.dtf.bot.printerra.orders.service;
import com.dtf.bot.printerra.orders.api.OutboxDeliveryApi;
import com.dtf.bot.printerra.orders.exception.NotificationPublishException;
import com.dtf.bot.printerra.orders.spi.*;
import java.time.*;
public class OutboxDeliveryService implements OutboxDeliveryApi {
    private final OutboxRepositoryPort repository;
    private final NotificationsPort notifications;
    private final Clock clock;
    public OutboxDeliveryService(OutboxRepositoryPort repository, NotificationsPort notifications, Clock clock) {
        this.repository=repository; this.notifications=notifications; this.clock=clock;
    }
    @Override public boolean deliverNext() {
        Instant now = clock.instant();
        var found = repository.claimNext(now, now.plusSeconds(120));
        if (found.isEmpty()) return false;
        var claim = found.get();
        try { notifications.publish(claim.event()); }
        catch (NotificationPublishException ex) {
            if (ex.permanent()) repository.markFailed(claim, ex.getMessage(), clock.instant());
            else repository.reschedule(claim, ex.getMessage(),
                    clock.instant().plusSeconds(Math.min(300, 5L << Math.min(6, Math.max(0, claim.attempts()-1)))));
            return true;
        }
        repository.markDelivered(claim, clock.instant());
        return true;
    }
}
