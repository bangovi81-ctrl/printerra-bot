package com.dtf.bot.printerra.orders.model;
import java.util.List;
public record OrderPage(List<OrderAggregate> orders, long total) {
    public OrderPage { orders = List.copyOf(orders); }
}
