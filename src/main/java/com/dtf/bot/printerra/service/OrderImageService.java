package com.dtf.bot.printerra.service;

import com.dtf.bot.printerra.dto.ImageDraft;
import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.entity.OrderImage;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import com.dtf.bot.printerra.exception.OrderNotFoundException;
import com.dtf.bot.printerra.mapper.OrderMapper;
import com.dtf.bot.printerra.repository.OrderImageRepository;
import com.dtf.bot.printerra.repository.OrderRepository;
import com.dtf.bot.printerra.validation.OrderValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderImageService {
    private final OrderRepository orderRepository;
    private final OrderImageRepository orderImageRepository;
    private final OrderMapper orderMapper;
    private final OrderValidator orderValidator;

    // CREATE
    public OrderImage addImage(Integer orderId, ImageDraft draft) {

        orderValidator.validateImage(draft);

        Order order = getOrderForUpdate(orderId);
        if (order.getOtherFile() != null) {
            throw new InvalidOrderException("У заказа уже есть другой файл");
        }

        if (orderImageRepository.existsById(draft.getImageUuid())) {
            throw new InvalidOrderException(
                    "Изображение с таким UUID уже существует"
            );
        }

        OrderImage image = orderMapper.toImageEntity(draft);

        order.addImage(image);

        return image;
    }

    // READ ALL
    @Transactional(readOnly = true)
    public List<OrderImage> getImages(Integer orderId) {

        Order order = orderRepository.findByOrderId(orderId)
                .orElseThrow(() -> new OrderNotFoundException(
                        "Заказ не найден: " + orderId
                ));

        return List.copyOf(order.getImages());
    }

    // READ ONE
    @Transactional(readOnly = true)
    public OrderImage getImage(Integer orderId, UUID imageUuid) {

        return orderImageRepository
                .findByImageUuidAndOrder_OrderId(imageUuid, orderId)
                .orElseThrow(() -> new InvalidOrderException(
                        "Изображение не найдено в заказе: " + orderId
                ));
    }

    // UPDATE
    public OrderImage updateImage(
            Integer orderId,
            UUID imageUuid,
            ImageDraft draft) {

        orderValidator.validateImage(draft);

        Order order = getOrderForUpdate(orderId);

        OrderImage image = findImage(order, imageUuid);

        if (!image.getImageUuid().equals(draft.getImageUuid())) {
            throw new InvalidOrderException(
                    "UUID изображения нельзя изменять"
            );
        }

        image.setFilePath(draft.getFilePath());
        image.setOriginalFilename(draft.getOriginalFilename());
        image.setSizeType(draft.getSizeType());
        image.setWidthMm(draft.getWidthMm());
        image.setHeightMm(draft.getHeightMm());

        return image;
    }

    // DELETE
    public void deleteImage(Integer orderId, UUID imageUuid) {

        Order order = getOrderForUpdate(orderId);

        OrderImage image = findImage(order, imageUuid);

        if (order.getImages().size() <= 1) {
            throw new InvalidOrderException(
                    "Нельзя удалить последнее изображение заказа"
            );
        }

        order.removeImage(image);
    }

    // Получение заказа с блокировкой для редактирования
    private Order getOrderForUpdate(Integer orderId) {

        return orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(
                        "Заказ не найден: " + orderId
                ));
    }

    // Поиск изображения внутри заказа
    private OrderImage findImage(Order order, UUID imageUuid) {

        return order.getImages()
                .stream()
                .filter(image ->
                        image.getImageUuid().equals(imageUuid))
                .findFirst()
                .orElseThrow(() -> new InvalidOrderException(
                        "Изображение не найдено в заказе"
                ));
    }
}
