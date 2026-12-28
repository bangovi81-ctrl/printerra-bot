package com.dtf.bot.printerra.notifications.scheduler;

import com.dtf.bot.printerra.notifications.api.NotificationDeliveryApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

/** Invokes one delivery use case per tick; adapter depends on an API port. */
public class NotificationWorker {
    private static final Logger log = LoggerFactory.getLogger(NotificationWorker.class);
    private final NotificationDeliveryApi deliver;

    public NotificationWorker(NotificationDeliveryApi deliver) {
        this.deliver = deliver;
    }

    @Scheduled(fixedDelayString = "${app.notifications.poll-delay-ms:2000}")
    public void tick() {
        try {
            deliver.deliverNext();
        } catch (RuntimeException ex) {
            // The lease protects and allows recovery of unacknowledged sends.
            log.warn("Notification delivery tick failed; pending claims will be recovered");
        }
    }
}
