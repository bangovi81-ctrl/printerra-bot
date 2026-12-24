package com.dtf.bot.printerra.bot.callback;

import com.dtf.bot.printerra.bot.keyboard.EditOrderKeyboardFactory;
import com.dtf.bot.printerra.bot.keyboard.KeyboardSupport;
import com.dtf.bot.printerra.bot.keyboard.MainMenuKeyboardFactory;
import com.dtf.bot.printerra.dto.OrderDraft;
import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.enums.BotState;
import com.dtf.bot.printerra.enums.OrderStatus;
import com.dtf.bot.printerra.enums.PickupPoint;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import com.dtf.bot.printerra.mapper.OrderMapper;
import com.dtf.bot.printerra.service.OrderService;
import com.dtf.bot.printerra.service.SessionService;
import com.dtf.bot.printerra.session.UserSession;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

import java.util.Objects;
import java.util.Set;

/** Выбор заказа и обработка кнопок редактирования. */
@Component
public class EditOrderCallbackHandler implements CallbackActionHandler {

    private final OrderService orderService;
    private final SessionService sessionService;
    private final OrderMapper orderMapper;
    private final EditOrderKeyboardFactory editOrderKeyboardFactory;
    private final MainMenuKeyboardFactory mainMenuKeyboardFactory;
    private final CallbackMessageSender sender;

    public EditOrderCallbackHandler(
            OrderService orderService,
            SessionService sessionService,
            OrderMapper orderMapper,
            EditOrderKeyboardFactory editOrderKeyboardFactory,
            MainMenuKeyboardFactory mainMenuKeyboardFactory,
            CallbackMessageSender sender
    ) {
        this.orderService = orderService;
        this.sessionService = sessionService;
        this.orderMapper = orderMapper;
        this.editOrderKeyboardFactory = editOrderKeyboardFactory;
        this.mainMenuKeyboardFactory = mainMenuKeyboardFactory;
        this.sender = sender;
    }

    @Override
    public Set<String> actions() {
        return Set.of("UPDATE", "EDIT_FIELD", "EDIT_PICKUP", "EDIT_STATUS");
    }

    @Override
    public void handle(CallbackContext context) {

        switch (context.action()) {
            case "UPDATE" -> startEdit(context);
            case "EDIT_FIELD" -> handleEditField(context, context.argument(1));
            case "EDIT_PICKUP", "EDIT_STATUS" -> handleEditValue(
                    context,
                    Integer.valueOf(context.argument(1)),
                    context.argument(2)
            );
            default -> throw new IllegalArgumentException(
                    "Неизвестная команда редактирования"
            );
        }
    }

    private void startEdit(CallbackContext context) {

        context.requireState(BotState.MAIN_MENU);
        context.session().setState(BotState.WAITING_EDIT_ID);

        sender.send(context.chatId(),
                "Введите ID заказа для редактирования",
                KeyboardSupport.cancelOnly());
    }

    private void handleEditField(CallbackContext context, String field) {

        context.requireState(BotState.WAITING_EDIT_FIELD);

        UserSession session = context.session();
        Integer orderId = session.getSelectedOrderId();

        if (orderId == null) {
            throw new InvalidOrderException("Заказ не выбран");
        }

        String text;
        InlineKeyboardMarkup keyboard;

        switch (field) {
            case "PHONE" -> {
                text = "Введите новый номер телефона:";
                keyboard = KeyboardSupport.cancelOnly();
            }
            case "DESCRIPTION" -> {
                text = "Введите новое описание:";
                keyboard = KeyboardSupport.cancelOnly();
            }
            case "PICKUP_POINT" -> {
                text = "Выберите новый пункт выдачи:";
                keyboard = editOrderKeyboardFactory.editPickupPoints(orderId);
            }
            case "STATUS" -> {
                text = "Выберите новый статус заказа:";
                keyboard = editOrderKeyboardFactory.editStatuses(orderId);
            }
            default -> throw new InvalidOrderException("Неизвестное поле");
        }

        session.setSelectedField(field);
        session.setState(BotState.WAITING_EDIT_VALUE);

        sender.send(context.chatId(), text, keyboard);
    }

    private void handleEditValue(
            CallbackContext context,
            Integer orderId,
            String value
    ) {

        context.requireState(BotState.WAITING_EDIT_VALUE);

        UserSession session = context.session();

        String expectedField = context.action().equals("EDIT_PICKUP")
                ? "PICKUP_POINT" : "STATUS";

        if (!Objects.equals(session.getSelectedOrderId(), orderId)
                || !expectedField.equals(session.getSelectedField())) {
            throw new InvalidOrderException("Недопустимое действие");
        }

        Order order = orderService.getOrder(orderId);
        OrderDraft draft = orderMapper.toDraft(order);

        if (context.action().equals("EDIT_PICKUP")) {
            draft.setPickupPoint(PickupPoint.valueOf(value));
        } else {
            draft.setStatus(OrderStatus.valueOf(value));
        }

        orderService.updateOrder(orderId, draft);
        sessionService.clearSession(context.userId());

        sender.send(context.chatId(),
                "Заказ №" + orderId + " успешно обновлён",
                mainMenuKeyboardFactory.mainMenu());
    }
}
