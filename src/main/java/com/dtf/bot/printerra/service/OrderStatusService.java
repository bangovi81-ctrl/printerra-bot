package com.dtf.bot.printerra.service;

import com.dtf.bot.printerra.config.TelegramBotConfig;
import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.enums.OrderStatus;
import com.dtf.bot.printerra.event.OrderClosedEvent;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import com.dtf.bot.printerra.exception.OrderNotFoundException;
import com.dtf.bot.printerra.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderStatusService {
    private final OrderRepository orderRepository;
    private final TelegramBotConfig telegramBotConfig;
    private final ApplicationEventPublisher eventPublisher;

    /** Кнопка в уведомлении: только OPEN -> IN_PROGRESS. */
    public boolean takeOrder(Integer orderId, UUID notificationKey, Long actorId) {
        Order order = lockOrder(orderId);
        requireExecutor(order, actorId);

        if (notificationKey == null || !notificationKey.equals(order.getNotificationKey())) {
            throw new InvalidOrderException("Эта кнопка устарела");
        }
        if (order.getStatus() == OrderStatus.CLOSED) {
            throw new InvalidOrderException("Заказ уже закрыт");
        }
        if (order.getStatus() == OrderStatus.IN_PROGRESS) {
            return false;
        }
        order.setStatus(OrderStatus.IN_PROGRESS);
        return true;
    }

    /** Редактирование статуса через существующее меню. */
    public boolean changeStatus(Integer orderId, OrderStatus newStatus, Long actorId) {
        Order order = lockOrder(orderId);
        requireExecutor(order, actorId);
        if (newStatus == null) {
            throw new InvalidOrderException("Статус не указан");
        }

        if (order.getStatus() == newStatus) {
            return false;
        }
        order.setStatus(newStatus);
        if (newStatus == OrderStatus.CLOSED && order.getCreatorTelegramId() != null) {
            eventPublisher.publishEvent(new OrderClosedEvent(
                    order.getOrderId(), order.getCreatorTelegramId(),
                    order.getPickupPoint().getDisplayName()
            ));
        }
        return true;
    }

    private Order lockOrder(Integer orderId) {
        // PESSIMISTIC_WRITE: два одновременных нажатия не обработают один переход дважды.
        return orderRepository.findByOrderId(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Заказ не найден: " + orderId));
    }

    private void requireExecutor(Order order, Long actorId) {
        Long executor = order.getExecutorTelegramId();
        if (executor == null) {
            // Для заказов до V4 назначение отсутствует: используется текущий исполнитель.
            executor = telegramBotConfig.getExecutorUserId();
        }
        if (!telegramBotConfig.isAuthorized(actorId) || !Objects.equals(executor, actorId)) {
            throw new InvalidOrderException("Статус может менять только исполнитель заказа");
        }
    }
}
