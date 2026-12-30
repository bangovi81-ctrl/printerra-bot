package com.dtf.bot.printerra.orders.mapper;

import com.dtf.bot.printerra.orders.dto.OrderFileResponse;
import com.dtf.bot.printerra.orders.dto.OrderResponse;
import com.dtf.bot.printerra.orders.model.Order;
import com.dtf.bot.printerra.orders.model.OrderAggregate;

public class OrderMapper {
    private final PrintSizeMapper sizes;
    public OrderMapper(PrintSizeMapper sizes) { this.sizes = sizes; }
    public OrderResponse toResponse(OrderAggregate aggregate) {
        Order o = aggregate.order();
        var files = aggregate.files().stream().map(f -> new OrderFileResponse(
                f.fileId(), f.fileIndex(), f.originalName(), f.sizeBytes(), sizes.decode(f.printSize()),
                "/api/v1/orders/" + o.orderId() + "/files/" + f.fileId(), f.mugPosition(), f.comment())).toList();
        return new OrderResponse(o.orderId(), o.phone(), o.pickupPoint(), o.description(), o.status(),
                o.uploadMode(), o.fileCount(), o.creatorTelegramId(), o.executorTelegramId(),
                o.createdAt(), o.updatedAt(), files, o.category(), o.productType(), o.productName(), o.paymentStatus());
    }
}
