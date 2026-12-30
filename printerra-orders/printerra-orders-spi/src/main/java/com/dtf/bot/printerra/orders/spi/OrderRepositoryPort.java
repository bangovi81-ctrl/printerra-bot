package com.dtf.bot.printerra.orders.spi;

import com.dtf.bot.printerra.orders.enums.OrderStatus;
import com.dtf.bot.printerra.orders.model.*;

import java.util.List;
import java.util.Optional;

public interface OrderRepositoryPort {
    OrderAggregate create(OrderAggregate order, OrderEvent createdEvent);
    Optional<OrderAggregate> findById(int orderId);
    OrderPage list(OrderStatus status, int offset, int size);
    /** Version + creation UUID checked atomically. If event is not null insert it in same transaction. */
    OrderAggregate update(OrderAggregate expected, Order replacement, OrderEvent event);
    /** Update order and attachment print metadata atomically, keeping file identities and contents. */
    default OrderAggregate updateWithFiles(OrderAggregate expected, Order replacement, List<OrderFile> files, OrderEvent event) {
        if (!expected.files().equals(files))
            throw new UnsupportedOperationException("Attachment metadata updates are not supported by this adapter");
        return update(expected, replacement, event);
    }
    void delete(OrderAggregate expected);
}
