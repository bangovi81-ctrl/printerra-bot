package com.dtf.bot.printerra.bot.callback;

import com.dtf.bot.printerra.bot.keyboard.MainMenuKeyboardFactory;
import com.dtf.bot.printerra.enums.BotState;
import com.dtf.bot.printerra.service.OrderFormService;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Отмена операции и возвращение в главное меню. */
@Component
public class MainMenuCallbackHandler implements CallbackActionHandler {

    private final OrderFormService orderFormService;
    private final MainMenuKeyboardFactory mainMenuKeyboardFactory;
    private final CallbackMessageSender sender;

    public MainMenuCallbackHandler(
            OrderFormService orderFormService,
            MainMenuKeyboardFactory mainMenuKeyboardFactory,
            CallbackMessageSender sender
    ) {
        this.orderFormService = orderFormService;
        this.mainMenuKeyboardFactory = mainMenuKeyboardFactory;
        this.sender = sender;
    }

    @Override
    public Set<String> actions() {
        return Set.of("CANCEL", "ORDERS_BACK");
    }

    @Override
    public void handle(CallbackContext context) {

        switch (context.action()) {

            case "CANCEL" -> {
                orderFormService.cancelOrder(context.userId());

                sender.send(context.chatId(),
                        "Операция отменена",
                        mainMenuKeyboardFactory.mainMenu());
            }

            case "ORDERS_BACK" -> {
                context.requireState(BotState.MAIN_MENU);

                sender.send(context.chatId(),
                        "Главное меню:",
                        mainMenuKeyboardFactory.mainMenu());
            }

            default -> throw new IllegalArgumentException(
                    "Неизвестная команда главного меню"
            );
        }
    }
}
