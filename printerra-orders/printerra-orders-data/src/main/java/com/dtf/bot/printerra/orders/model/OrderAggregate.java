package com.dtf.bot.printerra.orders.model;
import java.util.List;
public record OrderAggregate(Order order, List<OrderFile> files) {
    public OrderAggregate { files = List.copyOf(files); }
}
