package com.dtf.bot.printerra.notifications.service;

import com.dtf.bot.printerra.notifications.api.NotificationsApi;
import com.dtf.bot.printerra.notifications.dto.NotificationResponse;
import com.dtf.bot.printerra.notifications.dto.OrderEventRequest;
import com.dtf.bot.printerra.notifications.exception.NotificationConflictException;
import com.dtf.bot.printerra.notifications.exception.NotificationNotFoundException;
import com.dtf.bot.printerra.notifications.mapper.NotificationMapper;
import com.dtf.bot.printerra.notifications.spi.NotificationRepositoryPort;
import com.dtf.bot.printerra.notifications.validation.NotificationValidator;
import java.time.Clock;
import java.util.UUID;

public class NotificationService implements NotificationsApi {
    private final NotificationRepositoryPort repository;
    private final NotificationValidator validator;
    private final NotificationMapper mapper;
    private final Clock clock;

    public NotificationService(NotificationRepositoryPort repository, NotificationValidator validator,
                               NotificationMapper mapper, Clock clock) {
        this.repository = repository;
        this.validator = validator;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public NotificationResponse enqueue(OrderEventRequest request) {
        var event = validator.validate(request);
        var stored = repository.enqueue(event, clock.instant());
        if (!event.equals(stored.event())) {
            throw new NotificationConflictException("eventId уже используется для другого события");
        }
        return mapper.toResponse(stored);
    }

    @Override
    public NotificationResponse get(UUID eventId) {
        return repository.findById(eventId).map(mapper::toResponse)
                .orElseThrow(() -> new NotificationNotFoundException("Событие не найдено"));
    }
}
