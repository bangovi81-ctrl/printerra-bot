package com.dtf.bot.printerra.bot;

import com.dtf.bot.printerra.bot.message.MainMenuMessageHandler;
import com.dtf.bot.printerra.bot.message.MessageContext;
import com.dtf.bot.printerra.bot.message.MessageSender;
import com.dtf.bot.printerra.bot.message.MessageStateHandler;
import com.dtf.bot.printerra.enums.BotState;
import com.dtf.bot.printerra.exception.FileStorageException;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import com.dtf.bot.printerra.exception.OrderAlreadyExistsException;
import com.dtf.bot.printerra.exception.OrderNotFoundException;
import com.dtf.bot.printerra.service.SessionService;
import com.dtf.bot.printerra.session.UserSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Получает сообщения, обрабатывает команды и маршрутизирует по BotState. */
@Slf4j
@Component
public class MessageHandler {

    private final SessionService sessionService;
    private final MainMenuMessageHandler mainMenuMessageHandler;
    private final MessageSender sender;
    private final Map<BotState, MessageStateHandler> handlers;

    public MessageHandler(
            SessionService sessionService,
            MainMenuMessageHandler mainMenuMessageHandler,
            MessageSender sender,
            List<MessageStateHandler> stateHandlers
    ) {
        this.sessionService = sessionService;
        this.mainMenuMessageHandler = mainMenuMessageHandler;
        this.sender = sender;

        Map<BotState, MessageStateHandler> registered =
                new EnumMap<>(BotState.class);

        for (MessageStateHandler handler : stateHandlers) {
            for (BotState state : handler.states()) {
                if (registered.putIfAbsent(state, handler) != null) {
                    throw new IllegalStateException(
                            "Состояние уже зарегистрировано: " + state
                    );
                }
            }
        }

        this.handlers = Map.copyOf(registered);
    }

    public void handle(Message message) {

        if (message == null || message.getFrom() == null) {
            return;
        }

        Long userId = message.getFrom().getId();
        Long chatId = message.getChatId();

        if (userId == null || chatId == null) {
            return;
        }

        try {
            UserSession session = sessionService.getSession(userId);

            MessageContext context = new MessageContext(
                    message, userId, chatId, session
            );

            if (mainMenuMessageHandler.handleCommand(context)) {
                return;
            }

            MessageStateHandler handler = handlers.get(session.getState());

            if (handler == null) {
                throw new InvalidOrderException(
                        "Неизвестное состояние пользователя"
                );
            }

            handler.handle(context);

        } catch (InvalidOrderException
                 | OrderNotFoundException
                 | OrderAlreadyExistsException
                 | FileStorageException e) {

            sender.send(chatId, e.getMessage(), null);

        } catch (RuntimeException e) {

            log.error(
                    "Ошибка обработки сообщения: {}",
                    e.getClass().getSimpleName()
            );

            sender.send(chatId,
                    "Произошла ошибка. Попробуйте ещё раз.",
                    null);
        }
    }
}
