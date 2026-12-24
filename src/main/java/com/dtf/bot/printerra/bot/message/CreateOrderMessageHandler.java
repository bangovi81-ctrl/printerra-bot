package com.dtf.bot.printerra.bot.message;

import com.dtf.bot.printerra.bot.keyboard.CreateOrderKeyboardFactory;
import com.dtf.bot.printerra.bot.keyboard.KeyboardSupport;
import com.dtf.bot.printerra.config.FileStorageConfig;
import com.dtf.bot.printerra.dto.OrderDraft;
import com.dtf.bot.printerra.enums.BotState;
import com.dtf.bot.printerra.exception.FileStorageException;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import com.dtf.bot.printerra.service.OrderFormService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.objects.File;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.Set;

import static com.dtf.bot.printerra.bot.message.MessageInputParser.*;

/** Обработка последовательного заполнения формы нового заказа. */
@Slf4j
@Component
public class CreateOrderMessageHandler implements MessageStateHandler {

    private final TelegramClient telegramClient;
    private final OrderFormService orderFormService;
    private final CreateOrderKeyboardFactory createOrderKeyboardFactory;
    private final FileStorageConfig fileStorageConfig;
    private final OrderMessageFormatter formatter;
    private final MessageSender sender;

    public CreateOrderMessageHandler(
            TelegramClient telegramClient,
            OrderFormService orderFormService,
            CreateOrderKeyboardFactory createOrderKeyboardFactory,
            FileStorageConfig fileStorageConfig,
            OrderMessageFormatter formatter,
            MessageSender sender
    ) {
        this.telegramClient = telegramClient;
        this.orderFormService = orderFormService;
        this.createOrderKeyboardFactory = createOrderKeyboardFactory;
        this.fileStorageConfig = fileStorageConfig;
        this.formatter = formatter;
        this.sender = sender;
    }

    @Override
    public Set<BotState> states() {
        return Set.of(
                BotState.WAITING_ORDER_ID,
                BotState.WAITING_IMAGE,
                BotState.WAITING_IMAGE_SIZE,
                BotState.WAITING_CUSTOM_WIDTH,
                BotState.WAITING_CUSTOM_HEIGHT,
                BotState.WAITING_MORE_IMAGES,
                BotState.WAITING_PHONE,
                BotState.WAITING_PICKUP_POINT,
                BotState.WAITING_DESCRIPTION,
                BotState.WAITING_CONFIRMATION
        );
    }

    @Override
    public void handle(MessageContext context) {

        Message message = context.message();
        Long userId = context.userId();
        Long chatId = context.chatId();

        switch (context.session().getState()) {
            case WAITING_ORDER_ID -> handleOrderId(message, userId, chatId);
            case WAITING_IMAGE -> handleImage(message, userId, chatId);
            case WAITING_IMAGE_SIZE -> sender.send(
                    chatId,
                    "Выберите размер изображения:",
                    createOrderKeyboardFactory.imageSizes()
            );
            case WAITING_CUSTOM_WIDTH -> handleCustomWidth(message, userId, chatId);
            case WAITING_CUSTOM_HEIGHT -> handleCustomHeight(message, userId, chatId);
            case WAITING_MORE_IMAGES -> sender.send(
                    chatId,
                    "Желаете ли вы добавить ещё одну картинку?",
                    createOrderKeyboardFactory.moreImages()
            );
            case WAITING_PHONE -> handlePhone(message, userId, chatId);
            case WAITING_PICKUP_POINT -> sender.send(
                    chatId,
                    "Выберите пункт выдачи:",
                    createOrderKeyboardFactory.pickupPoints()
            );
            case WAITING_DESCRIPTION -> handleDescription(message, userId, chatId);
            case WAITING_CONFIRMATION -> showPreview(userId, chatId);
            default -> throw new InvalidOrderException(
                    "Данное состояние не относится к созданию заказа"
            );
        }
    }

    private void handleOrderId(
            Message message, Long userId, Long chatId) {

        Integer orderId = parseOrderId(message);

        orderFormService.setOrderId(userId, orderId);

        sender.send(chatId,
                """
                        Отправьте только одно изображение как файл.
                        Допустимые форматы: PNG и JPEG.
                        Не отправляйте изображения альбомом.""",
                KeyboardSupport.cancelOnly());
    }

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

        sender.send(chatId,
                "Изображение загружено. Выберите размер:",
                createOrderKeyboardFactory.imageSizes());
    }

    private void handleCustomWidth(
            Message message, Long userId, Long chatId) {

        BigDecimal width = parseDimension(message);

        orderFormService.setCustomWidth(userId, width);

        sender.send(chatId,
                "Введите высоту изображения в миллиметрах:",
                KeyboardSupport.cancelOnly());
    }

    private void handleCustomHeight(
            Message message, Long userId, Long chatId) {

        BigDecimal height = parseDimension(message);

        orderFormService.setCustomHeight(userId, height);

        sender.send(chatId,
                "Желаете ли вы добавить ещё одну картинку?",
                createOrderKeyboardFactory.moreImages());
    }

    private void handlePhone(
            Message message, Long userId, Long chatId) {

        String phoneNumber = requireText(message);

        orderFormService.setPhoneNumber(
                userId, phoneNumber
        );

        sender.send(chatId,
                "Выберите пункт выдачи:",
                createOrderKeyboardFactory.pickupPoints());
    }

    private void handleDescription(
            Message message, Long userId, Long chatId) {

        String description = requireText(message);

        orderFormService.setDescription(
                userId, description
        );

        showPreview(userId, chatId);
    }

    private void showPreview(Long userId, Long chatId) {

        OrderDraft draft =
                orderFormService.getPreview(userId);

        sender.send(chatId,
                formatter.formatDraft(draft),
                createOrderKeyboardFactory.confirmCreate(draft.getOrderId()));
    }
}
