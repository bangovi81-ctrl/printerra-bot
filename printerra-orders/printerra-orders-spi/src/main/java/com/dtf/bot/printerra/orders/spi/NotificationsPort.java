package com.dtf.bot.printerra.orders.spi;
import com.dtf.bot.printerra.orders.model.OrderEvent;
public interface NotificationsPort { void publish(OrderEvent event); }
