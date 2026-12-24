package com.dtf.bot.printerra.bot.message;

import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.enums.BotState;
import com.dtf.bot.printerra.service.OrderService;
import com.dtf.bot.printerra.service.SessionService;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.Set;

import static com.dtf.bot.printerra.bot.message.MessageInputParser.parseOrderId;

/** Поиск сохраненного заказа по ID и отправка его данных и изображений. */
@Component
public class FindOrderMessageHandler implements MessageStateHandler {

    private final OrderService orderService;
    private final SessionService sessionService;
    private final OrderMessageFormatter formatter;
    private final OrderImageSender imageSender;
    private final MainMenuMessageHandler mainMenuMessageHandler;
    private final MessageSender sender;

    public FindOrderMessageHandler(
            OrderService orderService,
            SessionService sessionService,
            OrderMessageFormatter formatter,
            OrderImageSender imageSender,
            MainMenuMessageHandler mainMenuMessageHandler,
            MessageSender sender
    ) {
        this.orderService = orderService;
        this.sessionService = sessionService;
        this.formatter = formatter;
        this.imageSender = imageSender;
        this.mainMenuMessageHandler = mainMenuMessageHandler;
        this.sender = sender;
    }

    @Override
    public Set<BotState> states() {
        return Set.of(BotState.WAITING_SEARCH_ID);
    }

    @Override
    public void handle(MessageContext context) {
        handleSearch(context.message(), context.userId(), context.chatId());
    }

    private void handleSearch(
            Message message, Long userId, Long chatId) {

        Integer orderId = parseOrderId(message);

        Order order = orderService.getOrder(orderId);

        sessionService.clearSession(userId);

        sender.send(chatId, formatter.formatOrder(order), null);

        imageSender.sendOrderImages(chatId, order);

        mainMenuMessageHandler.showMainMenu(chatId);
    }
}
