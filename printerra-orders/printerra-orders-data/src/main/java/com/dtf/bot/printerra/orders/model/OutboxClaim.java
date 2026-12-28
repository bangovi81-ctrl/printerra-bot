package com.dtf.bot.printerra.orders.model;
import java.util.UUID;
public record OutboxClaim(OrderEvent event, UUID leaseToken, int attempts) {}
