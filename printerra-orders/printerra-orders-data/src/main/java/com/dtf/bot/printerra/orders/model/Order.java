package com.dtf.bot.printerra.orders.model;

import com.dtf.bot.printerra.orders.enums.*;

import java.time.Instant;
import java.util.UUID;

public record Order(
        int orderId, UUID creationEventId, UUID creatorUserId, long creatorTelegramId,
        long executorTelegramId, String phone, PickupPoint pickupPoint, String description,
        OrderStatus status, UploadMode uploadMode, int fileCount, long version,
        boolean callbackStarted, Instant createdAt, Instant updatedAt,
        OrderCategory category, ProductType productType, String productName, PaymentStatus paymentStatus
) {}
