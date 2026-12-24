package com.dtf.bot.printerra.bot.callback;

import com.dtf.bot.printerra.bot.OrderListHandler;
import com.dtf.bot.printerra.bot.keyboard.FindOrderKeyboardFactory;
import com.dtf.bot.printerra.bot.keyboard.KeyboardSupport;
import com.dtf.bot.printerra.enums.BotState;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Поиск по ID, выбор фильтра и вывод страниц заказов. */
@Component
public class FindOrderCallbackHandler implements CallbackActionHandler {

    private final FindOrderKeyboardFactory findOrderKeyboardFactory;
    private final OrderListHandler orderListHandler;
    private final CallbackMessageSender sender;

    public FindOrderCallbackHandler(
            FindOrderKeyboardFactory findOrderKeyboardFactory,
            OrderListHandler orderListHandler,
            CallbackMessageSender sender
    ) {
        this.findOrderKeyboardFactory = findOrderKeyboardFactory;
        this.orderListHandler = orderListHandler;
        this.sender = sender;
    }

    @Override
    public Set<String> actions() {
        return Set.of("READ", "ORDERS_MENU", "ORDERS");
    }

    @Override
    public void handle(CallbackContext context) {

        switch (context.action()) {
            case "READ" -> startSearch(context);
            case "ORDERS_MENU" -> showOrdersMenu(context);
            case "ORDERS" -> showOrders(context);
            default -> throw new IllegalArgumentException(
                    "Неизвестная команда поиска заказа"
            );
        }
    }

    private void startSearch(CallbackContext context) {

        context.requireState(BotState.MAIN_MENU);
        context.session().setState(BotState.WAITING_SEARCH_ID);

        sender.send(context.chatId(),
                "Введите ID заказа для поиска",
                KeyboardSupport.cancelOnly());
    }

    private void showOrdersMenu(CallbackContext context) {

        context.requireState(BotState.MAIN_MENU);

        if (context.isPrivateChat()) {
            return;
        }

        sender.send(context.chatId(),
                "Выберите категорию заказов:",
                findOrderKeyboardFactory.ordersFilterMenu());
    }

    private void showOrders(CallbackContext context) {

        if (context.isPrivateChat()) {
            return;
        }

        String filter = context.argument(1);
        int page = Integer.parseInt(context.argument(2));

        orderListHandler.sendOrders(context.chatId(), filter, page);
    }
}
