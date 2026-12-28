package com.dtf.bot.printerra.notifications.spi;

import com.dtf.bot.printerra.notifications.model.DeliveryClaim;
import com.dtf.bot.printerra.notifications.model.NotificationEvent;
import com.dtf.bot.printerra.notifications.model.NotificationRecord;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepositoryPort {
    NotificationRecord enqueue(NotificationEvent event, Instant now);
    Optional<NotificationRecord> findById(UUID eventId);

    Optional<DeliveryClaim> claimNext(Instant now, Instant leaseUntil, int maxAttempts);

    boolean markSent(DeliveryClaim claim, int telegramMessageId, Instant now);
    boolean markFailed(DeliveryClaim claim, String code, Instant now);
    boolean reschedule(DeliveryClaim claim, String code, Instant nextAttemptAt);
}
