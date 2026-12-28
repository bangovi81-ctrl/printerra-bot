package com.dtf.bot.printerra.orders.dto;
import java.util.List;
public record OrderPageResponse(List<OrderResponse> orders, int page, int size, long totalElements,
                                long totalPages, boolean hasPrevious, boolean hasNext) {
    public OrderPageResponse { orders = List.copyOf(orders); }
}
