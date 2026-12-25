package com.dtf.bot.printerra.bot.callback;

import com.dtf.bot.printerra.service.OrderStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/** Кнопка в уведомлении доступна независимо от текущего состояния формы. */
@Component
@RequiredArgsConstructor
public class NotificationCallbackHandler implements CallbackActionHandler {
    private final OrderStatusService orderStatusService;
    private final CallbackMessageSender sender;

    @Override
    public Set<String> actions() {
        return Set.of("TAKE_ORDER");
    }

    @Override
    public void handle(CallbackContext context) {
        Integer orderId = Integer.valueOf(context.argument(1));
        UUID key = UUID.fromString(context.argument(2));

        boolean changed = orderStatusService.takeOrder(orderId, key, context.userId());
        sender.send(context.chatId(),
                changed ? "Заказ №" + orderId + " принят в работу. Статус: В процессе."
                        : "Заказ №" + orderId + " уже в процессе.",
                null);
        // Не очищаем UserSession: сотрудник мог заполнять другую форму.
    }
}
