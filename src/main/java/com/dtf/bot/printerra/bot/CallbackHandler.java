package com.dtf.bot.printerra.bot;

import com.dtf.bot.printerra.dto.OrderDraft;
import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.enums.BotState;
import com.dtf.bot.printerra.enums.ImageSize;
import com.dtf.bot.printerra.enums.OrderStatus;
import com.dtf.bot.printerra.enums.PickupPoint;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import com.dtf.bot.printerra.exception.OrderAlreadyExistsException;
import com.dtf.bot.printerra.exception.OrderNotFoundException;
import com.dtf.bot.printerra.mapper.OrderMapper;
import com.dtf.bot.printerra.service.OrderFormService;
import com.dtf.bot.printerra.service.OrderService;
import com.dtf.bot.printerra.service.SessionService;
import com.dtf.bot.printerra.session.UserSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.Objects;

@Slf4j
@Component
@RequiredArgsConstructor
public class CallbackHandler {

    private final TelegramClient telegramClient;
    private final OrderFormService orderFormService;
    private final OrderService orderService;
    private final SessionService sessionService;
    private final KeyboardFactory keyboardFactory;
    private final OrderMapper orderMapper;
    private final OrderListHandler orderListHandler;

    public void handle(CallbackQuery callback) {

        answerCallback(callback.getId());

        if (callback.getMessage() == null
                || callback.getFrom() == null
                || callback.getData() == null) {
            return;
        }

        Long userId = callback.getFrom().getId();
        Long chatId = callback.getMessage().getChatId();

        String[] parts = callback.getData().split(":");

        UserSession session =
                sessionService.getSession(userId);

        try {

            switch (parts[0]) {

                case "CREATE" -> {

                    orderFormService.startOrder(userId);

                    send(chatId,
                            "Введите пятизначный ID заказа",
                            keyboardFactory.cancelOnly());
                }

                case "READ" -> {

                    requireState(session, BotState.MAIN_MENU);

                    session.setState(BotState.WAITING_SEARCH_ID);

                    send(chatId,
                            "Введите ID заказа для поиска",
                            keyboardFactory.cancelOnly());
                }

                case "UPDATE" -> {

                    requireState(session, BotState.MAIN_MENU);

                    session.setState(BotState.WAITING_EDIT_ID);

                    send(chatId,
                            "Введите ID заказа для редактирования",
                            keyboardFactory.cancelOnly());
                }

                case "DELETE" -> {

                    requireState(session, BotState.MAIN_MENU);

                    session.setState(BotState.WAITING_DELETE_ID);

                    send(chatId,
                            "Введите ID заказа для удаления",
                            keyboardFactory.cancelOnly());
                }

                case "SIZE" -> handleSize(
                        userId, chatId, getArgument(parts, 1)
                );

                case "MORE" -> handleMoreImages(
                        userId, chatId, getArgument(parts, 1)
                );

                case "PICKUP" -> handlePickupPoint(
                        userId, chatId, getArgument(parts, 1)
                );

                case "CONFIRM_CREATE" -> confirmCreate(
                        userId, chatId,
                        Integer.valueOf(getArgument(parts, 1))
                );

                case "CONFIRM_DELETE" -> confirmDelete(
                        userId, chatId,
                        Integer.valueOf(getArgument(parts, 1))
                );

                case "EDIT_FIELD" -> handleEditField(
                        session, chatId, getArgument(parts, 1)
                );

                case "EDIT_PICKUP", "EDIT_STATUS" ->
                        handleEditValue(
                                userId,
                                chatId,
                                parts[0],
                                Integer.valueOf(getArgument(parts, 1)),
                                getArgument(parts, 2)
                        );

                case "CANCEL" -> {

                    orderFormService.cancelOrder(userId);

                    send(chatId,
                            "Операция отменена",
                            keyboardFactory.mainMenu());
                }
                case "ORDERS" -> {

                    if (!Objects.equals(userId, chatId)) {
                        return;
                    }

                    String filter = getArgument(parts, 1);

                    int page = Integer.parseInt(
                            getArgument(parts, 2)
                    );

                    orderListHandler.sendOrders(
                            chatId,
                            filter,
                            page
                    );
                }
                case "ORDERS_MENU" -> {

                    requireState(session, BotState.MAIN_MENU);

                    if (!Objects.equals(userId, chatId)) {
                        return;
                    }

                    send(
                            chatId,
                            "Выберите категорию заказов:",
                            keyboardFactory.ordersFilterMenu()
                    );
                }
                case "ORDERS_BACK" -> {

                    requireState(session, BotState.MAIN_MENU);

                    send(
                            chatId,
                            "Главное меню:",
                            keyboardFactory.mainMenu()
                    );
                }
                default -> send(
                        chatId, "Неизвестная команда", null
                );
            }

        } catch (InvalidOrderException
                 | OrderNotFoundException
                 | OrderAlreadyExistsException e) {

            send(chatId, e.getMessage(), null);

        } catch (IllegalArgumentException e) {

            send(chatId, "Некорректные данные кнопки", null);

        } catch (RuntimeException e) {

            log.error(
                    "Ошибка обработки кнопки: {}",
                    e.getClass().getSimpleName()
            );

            send(chatId,
                    "Не удалось выполнить операцию.",
                    null);
        }
    }

    // Выбор формата изображения
    private void handleSize(
            Long userId, Long chatId, String value) {

        ImageSize size = ImageSize.valueOf(value);

        orderFormService.setImageSize(userId, size);

        if (size == ImageSize.CUSTOM) {

            send(chatId,
                    "Введите ширину изображения в миллиметрах:",
                    keyboardFactory.cancelOnly());

        } else {

            send(chatId,
                    "Желаете ли вы добавить ещё одну картинку?",
                    keyboardFactory.moreImages());
        }
    }

    // Добавление следующего изображения
    private void handleMoreImages(
            Long userId, Long chatId, String value) {

        boolean answer = switch (value) {

            case "YES" -> true;
            case "NO" -> false;

            default -> throw new InvalidOrderException(
                    "Необходимо выбрать Да или Нет"
            );
        };

        orderFormService.addMoreImages(userId, answer);

        if (answer) {

            send(chatId,
                    "Отправьте одно изображение как файл",
                    keyboardFactory.cancelOnly());

        } else {

            send(chatId,
                    "Введите номер телефона клиента:",
                    keyboardFactory.cancelOnly());
        }
    }

    // Выбор пункта выдачи
    private void handlePickupPoint(
            Long userId, Long chatId, String value) {

        PickupPoint pickupPoint =
                PickupPoint.valueOf(value);

        orderFormService.setPickupPoint(
                userId, pickupPoint
        );

        send(chatId,
                "Введите описание заказа:",
                keyboardFactory.cancelOnly());
    }

    // Подтверждение создания заказа
    private void confirmCreate(
            Long userId, Long chatId, Integer orderId) {

        OrderDraft draft =
                orderFormService.getPreview(userId);

        if (!Objects.equals(draft.getOrderId(), orderId)) {

            throw new InvalidOrderException(
                    "Кнопка относится к другому заказу"
            );
        }

        Order order =
                orderFormService.confirmOrder(userId);

        send(chatId,
                "Заказ №" + order.getOrderId()
                        + " успешно создан!",
                keyboardFactory.mainMenu());
    }

    // Подтверждение удаления заказа
    private void confirmDelete(
            Long userId, Long chatId, Integer orderId) {

        UserSession session =
                sessionService.getSession(userId);

        requireState(
                session, BotState.WAITING_DELETE_CONFIRMATION
        );

        if (!Objects.equals(
                session.getSelectedOrderId(), orderId)) {

            throw new InvalidOrderException(
                    "Кнопка относится к другому заказу"
            );
        }

        orderService.deleteOrder(orderId);

        sessionService.clearSession(userId);

        send(chatId,
                "Заказ №" + orderId + " удалён",
                keyboardFactory.mainMenu());
    }

    // Выбор редактируемого поля
    private void handleEditField(
            UserSession session,
            Long chatId,
            String field) {

        requireState(session, BotState.WAITING_EDIT_FIELD);

        Integer orderId = session.getSelectedOrderId();

        if (orderId == null) {
            throw new InvalidOrderException(
                    "Заказ не выбран"
            );
        }

        String text;
        InlineKeyboardMarkup keyboard;

        switch (field) {

            case "PHONE" -> {
                text = "Введите новый номер телефона:";
                keyboard = keyboardFactory.cancelOnly();
            }

            case "DESCRIPTION" -> {
                text = "Введите новое описание:";
                keyboard = keyboardFactory.cancelOnly();
            }

            case "PICKUP_POINT" -> {
                text = "Выберите новый пункт выдачи:";
                keyboard =
                        keyboardFactory.editPickupPoints(orderId);
            }

            case "STATUS" -> {
                text = "Выберите новый статус заказа:";
                keyboard =
                        keyboardFactory.editStatuses(orderId);
            }

            default -> throw new InvalidOrderException(
                    "Неизвестное поле"
            );
        }

        session.setSelectedField(field);

        session.setState(BotState.WAITING_EDIT_VALUE);

        send(chatId, text, keyboard);
    }

    // Редактирование статуса или пункта выдачи
    private void handleEditValue(
            Long userId,
            Long chatId,
            String action,
            Integer orderId,
            String value) {

        UserSession session =
                sessionService.getSession(userId);

        requireState(
                session, BotState.WAITING_EDIT_VALUE
        );

        String expectedField = action.equals("EDIT_PICKUP")
                ? "PICKUP_POINT" : "STATUS";

        if (!Objects.equals(
                session.getSelectedOrderId(), orderId)
                || !expectedField.equals(
                session.getSelectedField())) {

            throw new InvalidOrderException(
                    "Недопустимое действие"
            );
        }

        Order order = orderService.getOrder(orderId);

        OrderDraft draft = orderMapper.toDraft(order);

        if (action.equals("EDIT_PICKUP")) {

            draft.setPickupPoint(
                    PickupPoint.valueOf(value)
            );

        } else {

            draft.setStatus(
                    OrderStatus.valueOf(value)
            );
        }

        orderService.updateOrder(orderId, draft);

        sessionService.clearSession(userId);

        send(chatId,
                "Заказ №" + orderId + " успешно обновлён",
                keyboardFactory.mainMenu());
    }

    // Проверка состояния пользователя
    private void requireState(
            UserSession session, BotState expected) {

        if (session.getState() != expected) {

            throw new InvalidOrderException(
                    "Данная кнопка сейчас недоступна"
            );
        }
    }

    // Получение параметра callbackData
    private String getArgument(String[] parts, int index) {

        if (index >= parts.length || parts[index].isBlank()) {

            throw new IllegalArgumentException(
                    "Отсутствует параметр кнопки"
            );
        }

        return parts[index];
    }

    // Подтверждение получения CallbackQuery
    private void answerCallback(String callbackId) {

        try {

            telegramClient.execute(
                    AnswerCallbackQuery.builder()
                            .callbackQueryId(callbackId)
                            .build()
            );

        } catch (TelegramApiException e) {

            log.warn("Не удалось подтвердить CallbackQuery");
        }
    }

    // Отправка сообщения и клавиатуры
    private void send(
            Long chatId,
            String text,
            InlineKeyboardMarkup keyboard) {

        SendMessage message = SendMessage.builder()
                .chatId(chatId.toString())
                .text(text)
                .replyMarkup(keyboard)
                .build();

        try {

            telegramClient.execute(message);

        } catch (TelegramApiException e) {

            log.warn("Не удалось отправить сообщение");
        }
    }
}
