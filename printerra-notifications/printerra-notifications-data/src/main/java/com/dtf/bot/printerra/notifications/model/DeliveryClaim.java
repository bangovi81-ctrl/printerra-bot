package com.dtf.bot.printerra.notifications.model;

import java.util.UUID;

public record DeliveryClaim(NotificationEvent event, UUID leaseToken, int attempts) {}
