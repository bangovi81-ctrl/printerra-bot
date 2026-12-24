package com.dtf.bot.printerra.bot.callback;

import com.dtf.bot.printerra.bot.keyboard.KeyboardSupport;
import com.dtf.bot.printerra.bot.keyboard.MainMenuKeyboardFactory;
import com.dtf.bot.printerra.enums.BotState;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import com.dtf.bot.printerra.service.OrderService;
import com.dtf.bot.printerra.service.SessionService;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Set;

/** Запуск операции удаления и подтверждение выбранного заказа. */
@Component
public class DeleteOrderCallbackHandler implements CallbackActionHandler {

    private final OrderService orderService;
    private final SessionService sessionService;
    private final MainMenuKeyboardFactory mainMenuKeyboardFactory;
    private final CallbackMessageSender sender;

    public DeleteOrderCallbackHandler(
            OrderService orderService,
            SessionService sessionService,
            MainMenuKeyboardFactory mainMenuKeyboardFactory,
            CallbackMessageSender sender
    ) {
        this.orderService = orderService;
        this.sessionService = sessionService;
        this.mainMenuKeyboardFactory = mainMenuKeyboardFactory;
        this.sender = sender;
    }

    @Override
    public Set<String> actions() {
        return Set.of("DELETE", "CONFIRM_DELETE");
    }

    @Override
    public void handle(CallbackContext context) {

        switch (context.action()) {
            case "DELETE" -> startDelete(context);
            case "CONFIRM_DELETE" -> confirmDelete(
                    context,
                    Integer.valueOf(context.argument(1))
            );
            default -> throw new IllegalArgumentException(
                    "Неизвестная команда удаления"
            );
        }
    }

    private void startDelete(CallbackContext context) {

        context.requireState(BotState.MAIN_MENU);
        context.session().setState(BotState.WAITING_DELETE_ID);

        sender.send(context.chatId(),
                "Введите ID заказа для удаления",
                KeyboardSupport.cancelOnly());
    }

    private void confirmDelete(CallbackContext context, Integer orderId) {

        context.requireState(BotState.WAITING_DELETE_CONFIRMATION);

        if (!Objects.equals(
                context.session().getSelectedOrderId(), orderId)) {
            throw new InvalidOrderException(
                    "Кнопка относится к другому заказу"
            );
        }

        orderService.deleteOrder(orderId);
        sessionService.clearSession(context.userId());

        sender.send(context.chatId(),
                "Заказ №" + orderId + " удалён",
                mainMenuKeyboardFactory.mainMenu());
    }
}
