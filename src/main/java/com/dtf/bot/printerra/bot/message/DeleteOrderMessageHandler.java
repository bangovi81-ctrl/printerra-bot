package com.dtf.bot.printerra.bot.message;

import com.dtf.bot.printerra.bot.keyboard.DeleteOrderKeyboardFactory;
import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.enums.BotState;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import com.dtf.bot.printerra.service.OrderService;
import com.dtf.bot.printerra.session.UserSession;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.Set;

import static com.dtf.bot.printerra.bot.message.MessageInputParser.parseOrderId;

/** Поиск заказа для удаления и вывод клавиатуры подтверждения. */
@Component
public class DeleteOrderMessageHandler implements MessageStateHandler {

    private final OrderService orderService;
    private final DeleteOrderKeyboardFactory deleteOrderKeyboardFactory;
    private final OrderMessageFormatter formatter;
    private final MessageSender sender;

    public DeleteOrderMessageHandler(
            OrderService orderService,
            DeleteOrderKeyboardFactory deleteOrderKeyboardFactory,
            OrderMessageFormatter formatter,
            MessageSender sender
    ) {
        this.orderService = orderService;
        this.deleteOrderKeyboardFactory = deleteOrderKeyboardFactory;
        this.formatter = formatter;
        this.sender = sender;
    }

    @Override
    public Set<BotState> states() {
        return Set.of(
                BotState.WAITING_DELETE_ID,
                BotState.WAITING_DELETE_CONFIRMATION
        );
    }

    @Override
    public void handle(MessageContext context) {

        UserSession session = context.session();
        Long chatId = context.chatId();

        switch (session.getState()) {
            case WAITING_DELETE_ID -> handleDeleteId(
                    context.message(), session, chatId
            );
            case WAITING_DELETE_CONFIRMATION -> sender.send(
                    chatId,
                    "Подтвердите удаление заказа №" + session.getSelectedOrderId(),
                    deleteOrderKeyboardFactory.confirmDelete(
                            session.getSelectedOrderId()
                    )
            );
            default -> throw new InvalidOrderException(
                    "Данное состояние не относится к удалению заказа"
            );
        }
    }

    private void handleDeleteId(
            Message message,
            UserSession session,
            Long chatId) {

        Integer orderId = parseOrderId(message);

        Order order = orderService.getOrder(orderId);

        session.setSelectedOrderId(orderId);

        session.setState(
                BotState.WAITING_DELETE_CONFIRMATION
        );

        sender.send(chatId,
                formatter.formatOrder(order)
                        + "\n\nВы уверены, что хотите удалить заказ?",
                deleteOrderKeyboardFactory.confirmDelete(orderId));
    }
}
