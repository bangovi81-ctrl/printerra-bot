package com.dtf.bot.printerra.bot;


import com.dtf.bot.printerra.bot.keyboard.*;
import com.dtf.bot.printerra.config.FileStorageConfig;
import com.dtf.bot.printerra.dto.ImageDraft;
import com.dtf.bot.printerra.dto.OrderDraft;
import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.entity.OrderImage;
import com.dtf.bot.printerra.enums.BotState;
import com.dtf.bot.printerra.exception.FileStorageException;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import com.dtf.bot.printerra.exception.OrderAlreadyExistsException;
import com.dtf.bot.printerra.exception.OrderNotFoundException;
import com.dtf.bot.printerra.mapper.OrderMapper;
import com.dtf.bot.printerra.service.FileStorageService;
import com.dtf.bot.printerra.service.OrderFormService;
import com.dtf.bot.printerra.service.OrderService;
import com.dtf.bot.printerra.service.SessionService;
import com.dtf.bot.printerra.session.UserSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendDocument;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.File;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.security.Key;

@Slf4j
@Component
@RequiredArgsConstructor
public class MessageHandler {

    private final TelegramClient telegramClient;
    private final SessionService sessionService;
    private final OrderFormService orderFormService;
    private final OrderService orderService;
    private final OrderMapper orderMapper;
    private final MainMenuKeyboardFactory mainMenuKeyboardFactory;
    private final CreateOrderKeyboardFactory createOrderKeyboardFactory;
    private final EditOrderKeyboardFactory editOrderKeyboardFactory;
    private final DeleteOrderKeyboardFactory deleteOrderKeyboardFactory;
    private final FileStorageService fileStorageService;
    private final FileStorageConfig fileStorageConfig;

    // Основной метод обработки сообщения
    public void handle(Message message) {

        if (message.getFrom() == null) {
            return;
        }

        Long userId = message.getFrom().getId();
        Long chatId = message.getChatId();

        UserSession session =
                sessionService.getSession(userId);

        try {

            if (handleCommand(message, session, userId, chatId)) {
                return;
            }

            switch (session.getState()) {

                case MAIN_MENU -> showMainMenu(chatId);

                case WAITING_ORDER_ID -> handleOrderId(
                        message, userId, chatId
                );

                case WAITING_IMAGE -> handleImage(
                        message, userId, chatId
                );

                case WAITING_IMAGE_SIZE -> send(
                        chatId,
                        "Выберите размер изображения:",
                        createOrderKeyboardFactory.imageSizes()
                );

                case WAITING_CUSTOM_WIDTH -> handleCustomWidth(
                        message, userId, chatId
                );

                case WAITING_CUSTOM_HEIGHT -> handleCustomHeight(
                        message, userId, chatId
                );

                case WAITING_MORE_IMAGES -> send(
                        chatId,
                        "Желаете ли вы добавить ещё одну картинку?",
                        createOrderKeyboardFactory.moreImages()
                );

                case WAITING_PHONE -> handlePhone(
                        message, userId, chatId
                );

                case WAITING_PICKUP_POINT -> send(
                        chatId,
                        "Выберите пункт выдачи:",
                        createOrderKeyboardFactory.pickupPoints()
                );

                case WAITING_DESCRIPTION -> handleDescription(
                        message, userId, chatId
                );

                case WAITING_CONFIRMATION ->
                        showPreview(userId, chatId);

                case WAITING_SEARCH_ID -> handleSearch(
                        message, userId, chatId
                );

                case WAITING_EDIT_ID -> handleEditId(
                        message, session, chatId
                );

                case WAITING_EDIT_FIELD -> send(
                        chatId,
                        "Выберите поле для редактирования:",
                        editOrderKeyboardFactory.editFields()
                );

                case WAITING_EDIT_VALUE -> handleEditValue(
                        message, session, userId, chatId
                );

                case WAITING_DELETE_ID -> handleDeleteId(
                        message, session, chatId
                );

                case WAITING_DELETE_CONFIRMATION -> send(
                        chatId,
                        "Подтвердите удаление заказа №"
                                + session.getSelectedOrderId(),
                        deleteOrderKeyboardFactory.confirmDelete(
                                session.getSelectedOrderId()
                        )
                );
            }

        } catch (InvalidOrderException
                 | OrderNotFoundException
                 | OrderAlreadyExistsException
                 | FileStorageException e) {

            send(chatId, e.getMessage(), null);

        } catch (RuntimeException e) {

            log.error(
                    "Ошибка обработки сообщения: {}",
                    e.getClass().getSimpleName()
            );

            send(chatId,
                    "Произошла ошибка. Попробуйте ещё раз.",
                    null);
        }
    }

    // Обработка команд Telegram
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

                    send(chatId,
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

    // Получение ID нового заказа
    private void handleOrderId(
            Message message, Long userId, Long chatId) {

        Integer orderId = parseOrderId(message);

        orderFormService.setOrderId(userId, orderId);

        send(chatId,
                """
                        Отправьте только одно изображение как файл.
                        Допустимые форматы: PNG и JPEG.
                        Не отправляйте изображения альбомом.""",
                KeyboardSupport.cancelOnly());
    }

    // Загрузка изображения
    private void handleImage(
            Message message, Long userId, Long chatId) {

        if (message.getMediaGroupId() != null) {

            throw new InvalidOrderException(
                    "Нельзя отправлять изображения альбомом. "
                            + "Отправьте только один файл."
            );
        }

        if (!message.hasDocument()) {

            throw new InvalidOrderException(
                    "Отправьте изображение как файл (документ), "
                            + "а не как обычную фотографию."
            );
        }

        Number fileSize =
                message.getDocument().getFileSize();

        if (fileSize != null
                && fileSize.longValue()
                > fileStorageConfig.getMaxFileSizeBytes()) {

            throw new InvalidOrderException(
                    "Превышен допустимый размер файла"
            );
        }

        String fileId =
                message.getDocument().getFileId();

        try {

            GetFile request = GetFile.builder()
                    .fileId(fileId)
                    .build();

            File telegramFile =
                    telegramClient.execute(request);

            if (telegramFile.getFilePath() == null) {
                throw new FileStorageException(
                        "Не удалось получить путь к файлу"
                );
            }

            try (InputStream input =
                         telegramClient.downloadFileAsStream(
                                 telegramFile.getFilePath()
                         )) {

                orderFormService.addImage(userId, input);

            }

        } catch (TelegramApiException e) {

            throw new FileStorageException(
                    "Не удалось загрузить файл из Telegram", e
            );

        } catch (IOException e) {

            log.warn("Ошибка закрытия потока изображения");
        }

        send(chatId,
                "Изображение загружено. Выберите размер:",
                createOrderKeyboardFactory.imageSizes());
    }

    // Получение собственной ширины
    private void handleCustomWidth(
            Message message, Long userId, Long chatId) {

        BigDecimal width = parseDimension(message);

        orderFormService.setCustomWidth(userId, width);

        send(chatId,
                "Введите высоту изображения в миллиметрах:",
                KeyboardSupport.cancelOnly());
    }

    // Получение собственной высоты
    private void handleCustomHeight(
            Message message, Long userId, Long chatId) {

        BigDecimal height = parseDimension(message);

        orderFormService.setCustomHeight(userId, height);

        send(chatId,
                "Желаете ли вы добавить ещё одну картинку?",
                createOrderKeyboardFactory.moreImages());
    }

    // Получение телефона
    private void handlePhone(
            Message message, Long userId, Long chatId) {

        String phoneNumber = requireText(message);

        orderFormService.setPhoneNumber(
                userId, phoneNumber
        );

        send(chatId,
                "Выберите пункт выдачи:",
                createOrderKeyboardFactory.pickupPoints());
    }

    // Получение описания
    private void handleDescription(
            Message message, Long userId, Long chatId) {

        String description = requireText(message);

        orderFormService.setDescription(
                userId, description
        );

        showPreview(userId, chatId);
    }

    // Предпросмотр заказа
    private void showPreview(Long userId, Long chatId) {

        OrderDraft draft =
                orderFormService.getPreview(userId);

        send(chatId,
                formatDraft(draft),
                createOrderKeyboardFactory.confirmCreate(draft.getOrderId()));
    }

    // Поиск заказа
    private void handleSearch(
            Message message, Long userId, Long chatId) {

        Integer orderId = parseOrderId(message);

        Order order = orderService.getOrder(orderId);

        sessionService.clearSession(userId);

        send(chatId, formatOrder(order), null);

        sendOrderImages(chatId, order);

        showMainMenu(chatId);
    }

    // Получение ID для редактирования
    private void handleEditId(
            Message message,
            UserSession session,
            Long chatId) {

        Integer orderId = parseOrderId(message);

        Order order = orderService.getOrder(orderId);

        session.setSelectedOrderId(order.getOrderId());
        session.setSelectedField(null);

        session.setState(BotState.WAITING_EDIT_FIELD);

        send(chatId,
                formatOrder(order)
                        + "\n\nВыберите поле для редактирования:",
                editOrderKeyboardFactory.editFields());
    }

    // Редактирование текстовых полей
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

            send(chatId,
                    "Выберите пункт выдачи:",
                    editOrderKeyboardFactory.editPickupPoints(orderId));

            return;
        }

        if (field.equals("STATUS")) {

            send(chatId,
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

        send(chatId,
                "Заказ №" + orderId + " успешно обновлён",
                mainMenuKeyboardFactory.mainMenu());
    }

    // Получение ID для удаления
    private void handleDeleteId(
            Message message,
            UserSession session,
            Long chatId) {

        Integer orderId = parseOrderId(message);

        Order order = orderService.getOrder(orderId);

        session.setSelectedOrderId(orderId);

        session.setState(
                BotState.WAITING_DELETE_CONFIRMATION
        );

        send(chatId,
                formatOrder(order)
                        + "\n\nВы уверены, что хотите удалить заказ?",
                deleteOrderKeyboardFactory.confirmDelete(orderId));
    }

    // Получение текста сообщения
    private String requireText(Message message) {

        if (!message.hasText()
                || message.getText().isBlank()) {

            throw new InvalidOrderException(
                    "Необходимо ввести текст"
            );
        }

        return message.getText().trim();
    }

    // Преобразование ID заказа
    private Integer parseOrderId(Message message) {

        String text = requireText(message);

        if (!text.matches("[1-9][0-9]{4}")) {

            throw new InvalidOrderException(
                    "ID заказа должен состоять из пяти цифр"
            );
        }

        return Integer.valueOf(text);
    }

    // Преобразование размера изображения
    private BigDecimal parseDimension(Message message) {

        String text = requireText(message)
                .replace(',', '.');

        if (!text.matches("[0-9]+(\\.[0-9]{1,2})?")) {

            throw new InvalidOrderException(
                    "Введите размер в миллиметрах, "
                            + "например 250 или 150.5"
            );
        }

        return new BigDecimal(text);
    }

    // Формирование текста черновика
    private String formatDraft(OrderDraft draft) {

        StringBuilder text = new StringBuilder();

        text.append("Проверьте заказ №")
                .append(draft.getOrderId())
                .append("\n\n");

        text.append("Телефон: ")
                .append(draft.getPhoneNumber())
                .append("\n");

        text.append("Пункт выдачи: ")
                .append(draft.getPickupPoint().getDisplayName())
                .append("\n");

        text.append("Статус: ")
                .append(draft.getStatus().getDisplayName())
                .append("\n");

        text.append("Описание: ")
                .append(draft.getDescription())
                .append("\n\n");

        text.append("Изображения: ")
                .append(draft.getImages().size())
                .append("\n");

        int index = 1;

        for (ImageDraft image : draft.getImages()) {

            text.append(index++)
                    .append(". ")
                    .append(image.getSizeType().getDisplayName())
                    .append(" — ")
                    .append(image.getWidthMm().toPlainString())
                    .append(" × ")
                    .append(image.getHeightMm().toPlainString())
                    .append(" мм\n");
        }

        return text.toString();
    }

    // Формирование текста сохранённого заказа
    private String formatOrder(Order order) {

        return formatDraft(orderMapper.toDraft(order))
                .replaceFirst("Проверьте заказ", "Заказ");
    }

    // Отправка оригинальных изображений заказа
    private void sendOrderImages(Long chatId, Order order) {

        int index = 1;

        for (OrderImage image : order.getImages()) {

            try {

                java.io.File file = fileStorageService
                        .getFile(image.getFilePath())
                        .toFile();

                SendDocument document = SendDocument.builder()
                        .chatId(chatId.toString())
                        .document(new InputFile(file))
                        .caption(
                                "Изображение №" + index
                                        + " — "
                                        + image.getSizeType().getDisplayName()
                        )
                        .build();

                telegramClient.execute(document);

            } catch (TelegramApiException
                     | FileStorageException e) {

                send(chatId,
                        "Не удалось отправить изображение №" + index,
                        null);
            }

            index++;
        }
    }

    // Главное меню
    private void showMainMenu(Long chatId) {

        send(chatId,
                "Printerra — выберите действие:",
                mainMenuKeyboardFactory.mainMenu());
    }

    // Отправка сообщения в Telegram
    private void send(
            Long chatId,
            String text,
            InlineKeyboardMarkup keyboard) {

        try {

            int offset = 0;

            while (offset < text.length()) {

                int end = Math.min(
                        offset + 3500, text.length()
                );

                if (end < text.length()
                        && Character.isHighSurrogate(
                        text.charAt(end - 1))) {
                    end--;
                }

                boolean lastPart = end == text.length();

                SendMessage message = SendMessage.builder()
                        .chatId(chatId.toString())
                        .text(text.substring(offset, end))
                        .replyMarkup(lastPart ? keyboard : null)
                        .build();

                telegramClient.execute(message);

                offset = end;
            }

        } catch (TelegramApiException e) {

            log.warn("Не удалось отправить сообщение");
        }
    }
}