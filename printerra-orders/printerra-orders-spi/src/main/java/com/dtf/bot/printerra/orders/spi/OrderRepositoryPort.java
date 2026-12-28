package com.dtf.bot.printerra.orders.spi;
import com.dtf.bot.printerra.orders.model.*;
import com.dtf.bot.printerra.orders.enums.OrderStatus;
import java.util.Optional;
public interface OrderRepositoryPort {
    OrderAggregate create(OrderAggregate order, OrderEvent createdEvent);
    Optional<OrderAggregate> findById(int orderId);
    OrderPage list(OrderStatus status, int offset, int size);
    /** Version + creation UUID checked atomically. If event is not null insert it in same transaction. */
    OrderAggregate update(OrderAggregate expected, Order replacement, OrderEvent event);
    void delete(OrderAggregate expected);
}
