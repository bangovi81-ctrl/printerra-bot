package com.dtf.bot.printerra.orders.dto;
import com.dtf.bot.printerra.orders.enums.*;
import java.time.Instant;
import java.util.List;
public record OrderResponse(int orderId, String phone, PickupPoint pickupPoint, String description,
        OrderStatus status, UploadMode uploadMode, int fileCount, long creatorTelegramId,
        long executorTelegramId, Instant createdAt, Instant updatedAt, List<OrderFileResponse> files) {
    public OrderResponse { files = List.copyOf(files); }
}
