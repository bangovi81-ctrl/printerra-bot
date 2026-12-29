package com.dtf.bot.printerra.orders.service;

import com.dtf.bot.printerra.orders.api.InternalOrdersApi;
import com.dtf.bot.printerra.orders.dto.StartOrderRequest;
import com.dtf.bot.printerra.orders.dto.StartOrderResponse;
import com.dtf.bot.printerra.orders.enums.OrderStatus;
import com.dtf.bot.printerra.orders.exception.AccessDeniedException;
import com.dtf.bot.printerra.orders.exception.InvalidOrderException;
import com.dtf.bot.printerra.orders.exception.OrderConflictException;
import com.dtf.bot.printerra.orders.exception.OrderNotFoundException;
import com.dtf.bot.printerra.orders.security.OrderAccessPolicy;
import com.dtf.bot.printerra.orders.security.OrderAuthenticationService;
import com.dtf.bot.printerra.orders.spi.OrderRepositoryPort;
import com.dtf.bot.printerra.orders.validation.OrderValidator;

import java.time.Clock;

public class InternalOrderService implements InternalOrdersApi {
    private final OrderRepositoryPort repository;
    private final OrderAuthenticationService authentication;
    private final OrderAccessPolicy policy;
    private final OrderValidator validator;
    private final Clock clock;
    public InternalOrderService(OrderRepositoryPort repository, OrderAuthenticationService authentication,
                                OrderAccessPolicy policy, OrderValidator validator, Clock clock) {
        this.repository=repository; this.authentication=authentication; this.policy=policy; this.validator=validator; this.clock=clock;
    }
    @Override public StartOrderResponse start(int id, StartOrderRequest request) {
        validator.validateId(id);
        if (request == null || request.creationEventId() == null || request.executorTelegramId() == null
                || request.executorTelegramId() <= 0) throw new InvalidOrderException("Некорректная команда");
        var actor = authentication.activeActor(request.executorTelegramId());
        var original = repository.findById(id).orElseThrow(() -> new OrderNotFoundException("Заказ не найден"));
        var o = original.order();
        if (actor.telegramId() != o.executorTelegramId()) throw new AccessDeniedException("Команда предназначена назначенному исполнителю");
        policy.requireExecutor(actor, o);
        if (!o.creationEventId().equals(request.creationEventId())) throw new OrderConflictException("Устаревшее событие");
        if (o.status() == OrderStatus.IN_PROGRESS && o.callbackStarted()) return new StartOrderResponse(id, OrderStatus.IN_PROGRESS);
        if (o.status() == OrderStatus.CLOSED || (o.status() == OrderStatus.OPEN && o.callbackStarted()))
            throw new OrderConflictException("Неподходящее состояние заказа");
        // OPEN -> IN_PROGRESS or acknowledge a manually-started order. Old button cannot restart after reset.
        repository.update(original, OrderService.change(o, OrderStatus.IN_PROGRESS, true, clock), null);
        return new StartOrderResponse(id, OrderStatus.IN_PROGRESS);
    }
}
