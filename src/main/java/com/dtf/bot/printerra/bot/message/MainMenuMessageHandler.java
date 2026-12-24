package com.dtf.bot.printerra.bot.message;

import com.dtf.bot.printerra.bot.keyboard.KeyboardSupport;
import com.dtf.bot.printerra.bot.keyboard.MainMenuKeyboardFactory;
import com.dtf.bot.printerra.enums.BotState;
import com.dtf.bot.printerra.service.OrderFormService;
import com.dtf.bot.printerra.session.UserSession;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.Set;

/** Главное меню и команды /start, /menu, /cancel. */
@Component
public class MainMenuMessageHandler implements MessageStateHandler {

    private final OrderFormService orderFormService;
    private final MainMenuKeyboardFactory mainMenuKeyboardFactory;
    private final MessageSender sender;

    public MainMenuMessageHandler(
            OrderFormService orderFormService,
            MainMenuKeyboardFactory mainMenuKeyboardFactory,
            MessageSender sender
    ) {
        this.orderFormService = orderFormService;
        this.mainMenuKeyboardFactory = mainMenuKeyboardFactory;
        this.sender = sender;
    }

    @Override
    public Set<BotState> states() {
        return Set.of(BotState.MAIN_MENU);
    }

    @Override
    public void handle(MessageContext context) {
        showMainMenu(context.chatId());
    }

    public boolean handleCommand(MessageContext context) {
        return handleCommand(
                context.message(),
                context.session(),
                context.userId(),
                context.chatId()
        );
    }

    private boolean handleCommand(
            Message message,
            UserSession session,
            Long userId,
            Long chatId) {

        if (!message.hasText()) {
            return false;
        }

        String text = message.getText().trim();

        switch (text) {

            case "/start", "/menu" -> {

                if (session.getState() == BotState.MAIN_MENU) {

                    showMainMenu(chatId);

                } else {

                    sender.send(chatId,
                            "У вас есть незавершённая операция. "
                                    + "Введите /cancel для её отмены.",
                            KeyboardSupport.cancelOnly());
                }

                return true;
            }

            case "/cancel" -> {

                orderFormService.cancelOrder(userId);

                showMainMenu(chatId);

                return true;
            }

            default -> {
                return false;
            }
        }
    }

    public void showMainMenu(Long chatId) {

        sender.send(chatId,
                "Printerra — выберите действие:",
                mainMenuKeyboardFactory.mainMenu());
    }
}
