package com.dtf.bot.printerra.bot.message;

import com.dtf.bot.printerra.bot.keyboard.EditOrderKeyboardFactory;
import com.dtf.bot.printerra.bot.keyboard.MainMenuKeyboardFactory;
import com.dtf.bot.printerra.dto.OrderDraft;
import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.enums.BotState;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import com.dtf.bot.printerra.mapper.OrderMapper;
import com.dtf.bot.printerra.service.OrderService;
import com.dtf.bot.printerra.service.SessionService;
import com.dtf.bot.printerra.session.UserSession;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.Set;

import static com.dtf.bot.printerra.bot.message.MessageInputParser.*;

/** Выбор заказа и обработка ввода при редактировании. */
@Component
public class EditOrderMessageHandler implements MessageStateHandler {

    private final OrderService orderService;
    private final SessionService sessionService;
    private final OrderMapper orderMapper;
    private final EditOrderKeyboardFactory editOrderKeyboardFactory;
    private final MainMenuKeyboardFactory mainMenuKeyboardFactory;
    private final OrderMessageFormatter formatter;
    private final MessageSender sender;

    public EditOrderMessageHandler(
            OrderService orderService,
            SessionService sessionService,
            OrderMapper orderMapper,
            EditOrderKeyboardFactory editOrderKeyboardFactory,
            MainMenuKeyboardFactory mainMenuKeyboardFactory,
            OrderMessageFormatter formatter,
            MessageSender sender
    ) {
        this.orderService = orderService;
        this.sessionService = sessionService;
        this.orderMapper = orderMapper;
        this.editOrderKeyboardFactory = editOrderKeyboardFactory;
        this.mainMenuKeyboardFactory = mainMenuKeyboardFactory;
        this.formatter = formatter;
        this.sender = sender;
    }

    @Override
    public Set<BotState> states() {
        return Set.of(
                BotState.WAITING_EDIT_ID,
                BotState.WAITING_EDIT_FIELD,
                BotState.WAITING_EDIT_VALUE
        );
    }

    @Override
    public void handle(MessageContext context) {

        Message message = context.message();
        UserSession session = context.session();
        Long chatId = context.chatId();

        switch (session.getState()) {
            case WAITING_EDIT_ID -> handleEditId(message, session, chatId);
            case WAITING_EDIT_FIELD -> sender.send(
                    chatId,
                    "Выберите поле для редактирования:",
                    editOrderKeyboardFactory.editFields()
            );
            case WAITING_EDIT_VALUE -> handleEditValue(
                    message, session, context.userId(), chatId
            );
            default -> throw new InvalidOrderException(
                    "Данное состояние не относится к редактированию заказа"
            );
        }
    }

    private void handleEditId(
            Message message,
            UserSession session,
            Long chatId) {

        Integer orderId = parseOrderId(message);

        Order order = orderService.getOrder(orderId);

        session.setSelectedOrderId(order.getOrderId());
        session.setSelectedField(null);

        session.setState(BotState.WAITING_EDIT_FIELD);

        sender.send(chatId,
                formatter.formatOrder(order)
                        + "\n\nВыберите поле для редактирования:",
                editOrderKeyboardFactory.editFields());
    }

    private void handleEditValue(
            Message message,
            UserSession session,
            Long userId,
            Long chatId) {

        Integer orderId = session.getSelectedOrderId();

        String field = session.getSelectedField();

        if (orderId == null || field == null) {

            throw new InvalidOrderException(
                    "Не выбрано поле для редактирования"
            );
        }

        if (field.equals("PICKUP_POINT")) {

            sender.send(chatId,
                    "Выберите пункт выдачи:",
                    editOrderKeyboardFactory.editPickupPoints(orderId));

            return;
        }

        if (field.equals("STATUS")) {

            sender.send(chatId,
                    "Выберите статус:",
                    editOrderKeyboardFactory.editStatuses(orderId));

            return;
        }

        String value = requireText(message);

        Order order = orderService.getOrder(orderId);

        OrderDraft draft = orderMapper.toDraft(order);

        switch (field) {

            case "PHONE" -> draft.setPhoneNumber(
                    value.replaceAll("[\\s()-]", "")
            );

            case "DESCRIPTION" -> draft.setDescription(value);

            default -> throw new InvalidOrderException(
                    "Неизвестное поле редактирования"
            );
        }

        orderService.updateOrder(orderId, draft);

        sessionService.clearSession(userId);

        sender.send(chatId,
                "Заказ №" + orderId + " успешно обновлён",
                mainMenuKeyboardFactory.mainMenu());
    }
}
