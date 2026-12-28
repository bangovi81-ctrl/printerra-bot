package com.dtf.bot.printerra.orders.dto;
import com.dtf.bot.printerra.orders.enums.OrderStatus;
public record StartOrderResponse(int orderId, OrderStatus status) {}
