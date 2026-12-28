package com.dtf.bot.printerra.notifications.controller;

import com.dtf.bot.printerra.notifications.api.NotificationsApi;
import com.dtf.bot.printerra.notifications.dto.NotificationResponse;
import com.dtf.bot.printerra.notifications.dto.OrderEventRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/internal/notifications/events")
public class NotificationsController {
    private final NotificationsApi notificationsApi;

    public NotificationsController(NotificationsApi notificationsApi) {
        this.notificationsApi = notificationsApi;
    }

    @PostMapping
    public ResponseEntity<NotificationResponse> enqueue(@RequestBody OrderEventRequest request) {
        return ResponseEntity.accepted().cacheControl(CacheControl.noStore()).body(notificationsApi.enqueue(request));
    }

    @GetMapping("/{eventId}")
    public ResponseEntity<NotificationResponse> get(@PathVariable("eventId") UUID eventId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(notificationsApi.get(eventId));
    }
}
