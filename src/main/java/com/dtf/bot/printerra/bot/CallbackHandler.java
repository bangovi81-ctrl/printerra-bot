package com.dtf.bot.printerra.bot;

import com.dtf.bot.printerra.bot.callback.CallbackActionHandler;
import com.dtf.bot.printerra.bot.callback.CallbackContext;
import com.dtf.bot.printerra.bot.callback.CallbackMessageSender;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import com.dtf.bot.printerra.exception.OrderAlreadyExistsException;
import com.dtf.bot.printerra.exception.OrderNotFoundException;
import com.dtf.bot.printerra.service.SessionService;
import com.dtf.bot.printerra.session.UserSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class CallbackHandler {

    private final SessionService sessionService;
    private final CallbackMessageSender sender;
    private final Map<String, CallbackActionHandler> handlers;

    public CallbackHandler(
            SessionService sessionService,
            CallbackMessageSender sender,
            List<CallbackActionHandler> actionHandlers
    ) {
        this.sessionService = sessionService;
        this.sender = sender;

        Map<String, CallbackActionHandler> registered = new HashMap<>();

        for (CallbackActionHandler handler : actionHandlers) {
            for (String action : handler.actions()) {
                if (registered.putIfAbsent(action, handler) != null) {
                    throw new IllegalStateException(
                            "Callback уже зарегистрирован: " + action
                    );
                }
            }
        }

        this.handlers = Map.copyOf(registered);
    }

    public void handle(CallbackQuery callback) {

        if (callback == null) {
            return;
        }

        if (callback.getId() != null) {
            sender.answerCallback(callback.getId());
        }

        if (callback.getMessage() == null
                || callback.getFrom() == null
                || callback.getData() == null) {
            return;
        }

        Long userId = callback.getFrom().getId();
        Long chatId = callback.getMessage().getChatId();

        if (chatId == null) {
            return;
        }

        List<String> parts = List.of(callback.getData().split(":"));

        try {
            if (parts.isEmpty() || parts.getFirst().isBlank()) {
                throw new IllegalArgumentException("Неизвестная команда");
            }

            UserSession session = sessionService.getSession(userId);

            CallbackContext context = new CallbackContext(
                    userId, chatId, session, parts
            );

            CallbackActionHandler handler = handlers.get(context.action());

            if (handler == null) {
                sender.send(chatId, "Неизвестная команда", null);
                return;
            }

            handler.handle(context);

        } catch (InvalidOrderException
                 | OrderNotFoundException
                 | OrderAlreadyExistsException e) {

            sender.send(chatId, e.getMessage(), null);

        } catch (IllegalArgumentException e) {

            sender.send(chatId, "Некорректные данные кнопки", null);

        } catch (RuntimeException e) {

            log.error(
                    "Ошибка обработки кнопки: {}",
                    e.getClass().getSimpleName()
            );

            sender.send(chatId,
                    "Не удалось выполнить операцию.",
                    null);
        }
    }
}
