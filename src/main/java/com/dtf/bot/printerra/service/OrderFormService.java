package com.dtf.bot.printerra.service;
import com.dtf.bot.printerra.dto.ImageDraft;
import com.dtf.bot.printerra.dto.OrderDraft;
import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.enums.BotState;
import com.dtf.bot.printerra.enums.ImageSize;
import com.dtf.bot.printerra.enums.PickupPoint;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import com.dtf.bot.printerra.exception.OrderAlreadyExistsException;
import com.dtf.bot.printerra.session.UserSession;
import com.dtf.bot.printerra.validation.OrderValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderFormService {

    private final SessionService sessionService;
    private final OrderService orderService;
    private final OrderValidator orderValidator;
    private final FileStorageService fileStorageService;

    // 1. Начало создания заказа
    public void startOrder(Long userId) {

        UserSession session = expectState(
                userId, BotState.MAIN_MENU
        );

        session.setOrderDraft(new OrderDraft());

        session.setState(BotState.WAITING_ORDER_ID);
    }

    // 2. Ввод ID заказа
    public void setOrderId(Long userId, Integer orderId) {

        UserSession session = expectState(
                userId, BotState.WAITING_ORDER_ID
        );

        orderValidator.validateOrderId(orderId);

        if (orderService.existsById(orderId)) {
            throw new OrderAlreadyExistsException(
                    "Заказ уже существует: " + orderId
            );
        }

        session.getOrderDraft().setOrderId(orderId);

        session.setState(BotState.WAITING_IMAGE);
    }

    // 3. Загрузка изображения
    public void addImage(Long userId, InputStream inputStream) {

        UserSession session = expectState(
                userId, BotState.WAITING_IMAGE
        );

        OrderDraft draft = session.getOrderDraft();

        ImageDraft image = new ImageDraft();

        String filePath = fileStorageService.saveTempFile(
                inputStream,
                image.getImageUuid()
        );

        image.setFilePath(filePath);

        draft.setCurrentImage(image);

        session.setState(BotState.WAITING_IMAGE_SIZE);
    }

    // 4. Выбор формата изображения
    public void setImageSize(Long userId, ImageSize size) {

        UserSession session = expectState(
                userId, BotState.WAITING_IMAGE_SIZE
        );

        if (size == null) {
            throw new InvalidOrderException(
                    "Не выбран формат изображения"
            );
        }

        ImageDraft image = getCurrentImage(session);

        image.applySize(size);

        if (size == ImageSize.CUSTOM) {

            session.setState(BotState.WAITING_CUSTOM_WIDTH);

        } else {

            completeImage(session);
        }
    }

    // 5. Ввод собственной ширины
    public void setCustomWidth(
            Long userId, BigDecimal width) {

        UserSession session = expectState(
                userId, BotState.WAITING_CUSTOM_WIDTH
        );

        orderValidator.validateDimension(width);

        getCurrentImage(session).setWidthMm(width);

        session.setState(BotState.WAITING_CUSTOM_HEIGHT);
    }

    // 6. Ввод собственной высоты
    public void setCustomHeight(
            Long userId, BigDecimal height) {

        UserSession session = expectState(
                userId, BotState.WAITING_CUSTOM_HEIGHT
        );

        orderValidator.validateDimension(height);

        getCurrentImage(session).setHeightMm(height);

        completeImage(session);
    }

    // 7. Добавить ещё одно изображение?
    public void addMoreImages(Long userId, boolean answer) {

        UserSession session = expectState(
                userId, BotState.WAITING_MORE_IMAGES
        );

        if (answer) {

            session.setState(BotState.WAITING_IMAGE);

        } else {

            session.setState(BotState.WAITING_PHONE);
        }
    }

    // 8. Ввод номера телефона
    public void setPhoneNumber(
            Long userId, String phoneNumber) {

        UserSession session = expectState(
                userId, BotState.WAITING_PHONE
        );

        if (phoneNumber != null) {
            phoneNumber = phoneNumber.replaceAll(
                    "[\\s()-]", ""
            );
        }

        orderValidator.validatePhoneNumber(phoneNumber);

        session.getOrderDraft().setPhoneNumber(phoneNumber);

        session.setState(BotState.WAITING_PICKUP_POINT);
    }

    // 9. Выбор пункта выдачи
    public void setPickupPoint(
            Long userId, PickupPoint pickupPoint) {

        UserSession session = expectState(
                userId, BotState.WAITING_PICKUP_POINT
        );

        if (pickupPoint == null) {
            throw new InvalidOrderException(
                    "Не указан пункт выдачи"
            );
        }

        session.getOrderDraft().setPickupPoint(pickupPoint);

        session.setState(BotState.WAITING_DESCRIPTION);
    }

    // 10. Ввод описания
    public void setDescription(
            Long userId, String description) {

        UserSession session = expectState(
                userId, BotState.WAITING_DESCRIPTION
        );

        if (description == null || description.isBlank()) {
            throw new InvalidOrderException(
                    "Описание не может быть пустым"
            );
        }

        session.getOrderDraft().setDescription(
                description.trim()
        );

        session.setState(BotState.WAITING_CONFIRMATION);
    }

    // 11. Предпросмотр заказа
    public OrderDraft getPreview(Long userId) {

        UserSession session = expectState(
                userId, BotState.WAITING_CONFIRMATION
        );

        OrderDraft draft = session.getOrderDraft();

        orderValidator.validate(draft);

        return draft;
    }

    // 12. Подтверждение и сохранение заказа
    public Order confirmOrder(Long userId) {

        UserSession session = expectState(
                userId, BotState.WAITING_CONFIRMATION
        );

        OrderDraft draft = session.getOrderDraft();

        orderValidator.validate(draft);

        List<String> copiedPaths = new ArrayList<>();

        Order order;

        try {

            OrderDraft savedDraft = prepareForStorage(
                    draft, copiedPaths
            );

            order = orderService.createOrder(savedDraft);

        } catch (RuntimeException e) {

            // Удаляем постоянные копии при ошибке сохранения
            copiedPaths.forEach(this::deleteQuietly);

            throw e;
        }

        // Заказ успешно сохранён — временные файлы не нужны
        cleanupTemporaryFiles(draft);

        sessionService.clearSession(userId);

        return order;
    }

    // 13. Отмена заполнения формы
    public void cancelOrder(Long userId) {

        UserSession session =
                sessionService.getSession(userId);

        cleanupTemporaryFiles(session.getOrderDraft());

        sessionService.clearSession(userId);
    }

    // Проверка ожидаемого состояния пользователя
    private UserSession expectState(
            Long userId, BotState expectedState) {

        UserSession session =
                sessionService.getSession(userId);

        if (session.getState() != expectedState) {

            throw new InvalidOrderException(
                    "Недопустимое действие. Текущее состояние: "
                            + session.getState()
            );
        }

        if (expectedState != BotState.MAIN_MENU
                && session.getOrderDraft() == null) {

            throw new InvalidOrderException(
                    "Черновик заказа отсутствует"
            );
        }

        return session;
    }

    // Получение текущего изображения
    private ImageDraft getCurrentImage(UserSession session) {

        ImageDraft image =
                session.getOrderDraft().getCurrentImage();

        if (image == null) {
            throw new InvalidOrderException(
                    "Текущее изображение отсутствует"
            );
        }

        return image;
    }

    // Завершение заполнения изображения
    private void completeImage(UserSession session) {

        OrderDraft draft = session.getOrderDraft();

        orderValidator.validateImage(
                getCurrentImage(session)
        );

        draft.completeCurrentImage();

        session.setState(BotState.WAITING_MORE_IMAGES);
    }

    // Подготовка копии заказа к сохранению
    private OrderDraft prepareForStorage(
            OrderDraft source,
            List<String> copiedPaths) {

        OrderDraft target = new OrderDraft();

        target.setOrderId(source.getOrderId());
        target.setPhoneNumber(source.getPhoneNumber());
        target.setPickupPoint(source.getPickupPoint());
        target.setDescription(source.getDescription());
        target.setStatus(source.getStatus());

        for (ImageDraft sourceImage : source.getImages()) {

            String permanentPath =
                    fileStorageService.copyToOrder(
                            source.getOrderId(),
                            sourceImage.getFilePath()
                    );

            copiedPaths.add(permanentPath);

            ImageDraft targetImage = new ImageDraft();

            targetImage.setImageUuid(sourceImage.getImageUuid());
            targetImage.setFilePath(permanentPath);
            targetImage.setSizeType(sourceImage.getSizeType());
            targetImage.setWidthMm(sourceImage.getWidthMm());
            targetImage.setHeightMm(sourceImage.getHeightMm());

            target.getImages().add(targetImage);
        }

        return target;
    }

    // Очистка временных изображений
    private void cleanupTemporaryFiles(OrderDraft draft) {

        if (draft == null) {
            return;
        }

        if (draft.getImages() != null) {

            for (ImageDraft image : draft.getImages()) {
                deleteTemporaryImage(image);
            }
        }

        deleteTemporaryImage(draft.getCurrentImage());
    }

    private void deleteTemporaryImage(ImageDraft image) {

        if (image != null
                && image.getFilePath() != null
                && image.getFilePath().startsWith("temp/")) {

            deleteQuietly(image.getFilePath());
        }
    }

    // Удаление файла без прерывания очистки
    private void deleteQuietly(String filePath) {

        try {

            fileStorageService.deleteFile(filePath);

        } catch (RuntimeException e) {

            log.warn(
                    "Не удалось удалить файл: {}", filePath, e
            );
        }
    }
}