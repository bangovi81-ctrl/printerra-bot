package com.dtf.bot.printerra.service;

import com.dtf.bot.printerra.dto.OrderDraft;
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
    private static final int PAGE_SIZE = 10;

    // CREATE
    public Order createOrder(OrderDraft draft) {

        orderValidator.validate(draft);

        if (orderRepository.existsById(draft.getOrderId())) {
            throw new OrderAlreadyExistsException(
                    "Заказ уже существует: " + draft.getOrderId()
            );
        }

        Order order = orderMapper.toEntity(draft);

        order.setStatus(OrderStatus.OPEN);

        entityManager.persist(order);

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

    // UPDATE
    public void updateOrder(Integer orderId, OrderDraft draft) {

        Order order = getOrder(orderId);

        orderValidator.validateOrderFields(draft);

        order.setPhoneNumber(draft.getPhoneNumber());
        order.setPickupPoint(draft.getPickupPoint());
        order.setDescription(draft.getDescription());
        order.setStatus(draft.getStatus());

    }

    // DELETE
    public void deleteOrder(Integer orderId) {

        Order order = getOrder(orderId);

        orderRepository.delete(order);
    }

    @Transactional(readOnly = true)
    public boolean existsById(Integer orderId) {
        return orderRepository.existsById(orderId);
    }
}
