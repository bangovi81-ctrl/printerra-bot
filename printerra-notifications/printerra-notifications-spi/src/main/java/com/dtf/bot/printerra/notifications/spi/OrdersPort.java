package com.dtf.bot.printerra.notifications.spi;

import com.dtf.bot.printerra.notifications.enums.StartOrderResult;
import java.util.UUID;

public interface OrdersPort {
    /** Orders checks event identity, current executor and OPEN -> IN_PROGRESS transition. */
    StartOrderResult startOrder(int orderId, UUID creationEventId, Long executorTelegramId);
}
