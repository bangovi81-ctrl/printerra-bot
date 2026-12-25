package com.dtf.bot.printerra.service;

import com.dtf.bot.printerra.dto.OrderDraft;
import com.dtf.bot.printerra.config.TelegramBotConfig;
import com.dtf.bot.printerra.event.OrderCreatedEvent;
import com.dtf.bot.printerra.enums.PickupPoint;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import org.springframework.context.ApplicationEventPublisher;
import java.util.UUID;
import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.enums.OrderStatus;
import com.dtf.bot.printerra.exception.OrderAlreadyExistsException;
import com.dtf.bot.printerra.exception.OrderNotFoundException;
import com.dtf.bot.printerra.mapper.OrderMapper;
import com.dtf.bot.printerra.repository.OrderRepository;
import com.dtf.bot.printerra.validation.OrderValidator;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final OrderValidator orderValidator;
    private final EntityManager entityManager;
    private final TelegramBotConfig telegramBotConfig;
    private final ApplicationEventPublisher eventPublisher;
    private static final int PAGE_SIZE = 10;

    // CREATE
    public Order createOrder(OrderDraft draft, Long creatorTelegramId) {

        orderValidator.validate(draft);
        if (!telegramBotConfig.isAuthorized(creatorTelegramId)) {
            throw new InvalidOrderException("Создатель заказа не авторизован");
        }
        if (!telegramBotConfig.isExecutorAllowed()) {
            throw new InvalidOrderException("Исполнитель заказов не настроен");
        }

        if (orderRepository.existsById(draft.getOrderId())) {
            throw new OrderAlreadyExistsException(
                    "Заказ уже существует: " + draft.getOrderId()
            );
        }

        Order order = orderMapper.toEntity(draft);

        order.setStatus(OrderStatus.OPEN);
        order.setCreatorTelegramId(creatorTelegramId);
        order.setExecutorTelegramId(telegramBotConfig.getExecutorUserId());
        order.setNotificationKey(UUID.randomUUID());

        entityManager.persist(order);

        eventPublisher.publishEvent(new OrderCreatedEvent(
                order.getOrderId(), order.getNotificationKey(),
                order.getExecutorTelegramId(),
                order.getPickupPoint().getDisplayName(),
                order.getDescription()
        ));

        return order;
    }

    // READ
    @Transactional(readOnly = true)
    public Order getOrder(Integer orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(
                        "Заказ не найден: " + orderId
                ));
        Hibernate.initialize(order.getOtherFile());
        return order;
    }

    @Transactional(readOnly = true)
    public Page<Order> getOrdersPage(
            OrderStatus status,
            int pageNumber
    ) {
        Pageable pageable = PageRequest.of(
                pageNumber,
                PAGE_SIZE,
                Sort.by("orderId").ascending()
        );

        Page<Order> orders;

        if (status == null) {
            orders = orderRepository.findAll(pageable);
        } else {
            orders = orderRepository.findByStatus(
                    status,
                    pageable
            );
        }

        orders.forEach(order -> {
            Hibernate.initialize(order.getImages());
            Hibernate.initialize(order.getOtherFile());
        });

        return orders;
    }

    // Редактирование обычных полей не должно перезаписывать статус заказа.
    public void updatePhone(Integer orderId, String phoneNumber) {
        orderValidator.validatePhoneNumber(phoneNumber);
        getOrderForUpdate(orderId).setPhoneNumber(phoneNumber);
    }

    public void updatePickupPoint(Integer orderId, PickupPoint pickupPoint) {
        if (pickupPoint == null) {
            throw new InvalidOrderException("Пункт выдачи не указан");
        }
        getOrderForUpdate(orderId).setPickupPoint(pickupPoint);
    }

    public void updateDescription(Integer orderId, String description) {
        if (description == null || description.isBlank()) {
            throw new InvalidOrderException("Описание не может быть пустым");
        }
        getOrderForUpdate(orderId).setDescription(description.trim());
    }

    private Order getOrderForUpdate(Integer orderId) {
        return orderRepository.findByOrderId(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Заказ не найден: " + orderId));
    }

    // DELETE
    public void deleteOrder(Integer orderId) {

        Order order = getOrderForUpdate(orderId);

        orderRepository.delete(order);
    }

    @Transactional(readOnly = true)
    public boolean existsById(Integer orderId) {
        return orderRepository.existsById(orderId);
    }
}
