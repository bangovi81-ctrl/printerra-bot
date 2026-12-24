package com.dtf.bot.printerra.validation;

import com.dtf.bot.printerra.dto.ImageDraft;
import com.dtf.bot.printerra.dto.OrderDraft;
import com.dtf.bot.printerra.dto.OrderFileDraft;
import com.dtf.bot.printerra.enums.AttachmentMode;
import com.dtf.bot.printerra.enums.ImageSize;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Component
public class OrderValidator {

    // Полная валидация заказа
    public void validate(OrderDraft draft) {

        validateOrderFields(draft);
        validateOrderId(draft.getOrderId());

        if (draft.getCurrentImage() != null) {
            throw new InvalidOrderException(
                    "Заполнение изображения не завершено"
            );
        }

        if (draft.getOtherFile() != null) {
            validateOtherFile(draft.getOtherFile());
            if (!draft.getImages().isEmpty()
                    || (draft.getAttachmentMode() != null
                        && draft.getAttachmentMode() != AttachmentMode.OTHER)) {
                throw new InvalidOrderException("Нельзя смешивать типы вложений");
            }
            return;
        }

        if (draft.getAttachmentMode() == AttachmentMode.OTHER
                || draft.getImages() == null || draft.getImages().isEmpty()) {
            throw new InvalidOrderException(
                    "Заказ должен содержать минимум одно изображение"
            );
        }

        if (draft.getAttachmentMode() != null
                && (draft.getExpectedFileCount() != draft.getImages().size()
                    || (draft.getAttachmentMode() == AttachmentMode.SINGLE
                        && draft.getExpectedFileCount() != 1)
                    || (draft.getAttachmentMode() == AttachmentMode.MULTIPLE
                        && draft.getExpectedFileCount() < 2)
                    || draft.getExpectedFileCount() > AttachmentMode.MAX_FILES)) {
            throw new InvalidOrderException("Загружено неверное количество файлов");
        }

        Set<UUID> imageIds = new HashSet<>();

        for (ImageDraft image : draft.getImages()) {

            validateImage(image);

            if (!imageIds.add(image.getImageUuid())) {
                throw new InvalidOrderException(
                        "Обнаружен повторяющийся UUID изображения"
                );
            }
        }
    }

    // Валидация основных полей заказа
    public void validateOrderFields(OrderDraft draft) {

        if (draft == null) {
            throw new InvalidOrderException(
                    "Заказ не может быть пустым"
            );
        }

        validatePhoneNumber(draft.getPhoneNumber());

        if (draft.getPickupPoint() == null) {
            throw new InvalidOrderException(
                    "Не указан пункт выдачи"
            );
        }

        if (draft.getDescription() == null
                || draft.getDescription().isBlank()) {
            throw new InvalidOrderException(
                    "Описание заказа не может быть пустым"
            );
        }

        if (draft.getStatus() == null) {
            throw new InvalidOrderException(
                    "Не указан статус заказа"
            );
        }
    }

    // Валидация ID заказа
    public void validateOrderId(Integer orderId) {

        if (orderId == null
                || orderId < 10000
                || orderId > 99999) {
            throw new InvalidOrderException(
                    "ID заказа должен состоять из пяти цифр"
            );
        }
    }

    // Валидация номера телефона
    public void validatePhoneNumber(String phoneNumber) {

        if (phoneNumber == null
                || !phoneNumber.matches("\\+?[0-9]{7,15}")) {
            throw new InvalidOrderException(
                    "Некорректный номер телефона"
            );
        }
    }

    // Валидация изображения
    public void validateImage(ImageDraft image) {

        if (image == null) {
            throw new InvalidOrderException(
                    "Изображение не может быть пустым"
            );
        }

        if (image.getImageUuid() == null) {
            throw new InvalidOrderException(
                    "UUID изображения отсутствует"
            );
        }

        if (image.getFilePath() == null
                || image.getFilePath().isBlank()
                || image.getFilePath().length() > 512) {
            throw new InvalidOrderException(
                    "Некорректный путь к изображению"
            );
        }

        validateFilename(image.getOriginalFilename());

        if (image.getSizeType() == null) {
            throw new InvalidOrderException(
                    "Не указан формат изображения"
            );
        }

        validateDimension(image.getWidthMm());
        validateDimension(image.getHeightMm());

        // Проверка соответствия стандартному формату
        if (image.getSizeType() != ImageSize.CUSTOM) {

            BigDecimal expectedWidth = BigDecimal.valueOf(
                    image.getSizeType().getWidthMm()
            );

            BigDecimal expectedHeight = BigDecimal.valueOf(
                    image.getSizeType().getHeightMm()
            );

            if (image.getWidthMm().compareTo(expectedWidth) != 0
                    || image.getHeightMm().compareTo(expectedHeight) != 0) {
                throw new InvalidOrderException(
                        "Размер изображения не соответствует формату"
                );
            }
        }
    }

    public void validateOtherFile(OrderFileDraft file) {
        if (file == null || file.fileUuid() == null
                || file.filePath() == null || file.filePath().isBlank()
                || file.filePath().length() > 512) {
            throw new InvalidOrderException("Некорректный файл заказа");
        }
        validateFilename(file.originalFilename());
    }

    private void validateFilename(String filename) {
        if (filename == null || filename.isBlank() || filename.length() > 255
                || filename.indexOf('/') >= 0 || filename.indexOf('\\') >= 0
                || filename.chars().anyMatch(Character::isISOControl)) {
            throw new InvalidOrderException("Некорректное имя файла");
        }
    }

    // Валидация ширины и высоты
    public void validateDimension(BigDecimal dimension) {

        if (dimension == null
                || dimension.signum() <= 0
                || dimension.scale() > 2
                || dimension.compareTo(
                new BigDecimal("99999999.99")) > 0) {

            throw new InvalidOrderException(
                    "Некорректный размер изображения"
            );
        }
    }
}
