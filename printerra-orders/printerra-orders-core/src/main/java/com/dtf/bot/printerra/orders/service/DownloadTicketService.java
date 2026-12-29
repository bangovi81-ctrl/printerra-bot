package com.dtf.bot.printerra.orders.service;

import com.dtf.bot.printerra.orders.api.DownloadTicketApi;
import com.dtf.bot.printerra.orders.api.OrdersApi;
import com.dtf.bot.printerra.orders.dto.DownloadTicketResponse;
import com.dtf.bot.printerra.orders.exception.AccessDeniedException;
import com.dtf.bot.printerra.orders.exception.FileNotFoundException;
import com.dtf.bot.printerra.orders.model.Actor;
import com.dtf.bot.printerra.orders.model.DownloadFile;
import com.dtf.bot.printerra.orders.security.OrderAuthenticationService;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Bounded, process-local download capabilities, suitable for one Orders instance. */
public final class DownloadTicketService implements DownloadTicketApi {
    private static final long TTL_SECONDS = 300;
    private static final int MAX_TICKETS = 2048;
    private final OrdersApi orders;
    private final OrderAuthenticationService authentication;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Ticket> tickets = new LinkedHashMap<>();

    private record Ticket(Actor owner, int orderId, UUID fileId, Instant expiresAt) {}

    public DownloadTicketService(OrdersApi orders, OrderAuthenticationService authentication, Clock clock) {
        this.orders = orders;
        this.authentication = authentication;
        this.clock = clock;
    }

    @Override
    public DownloadTicketResponse issue(Actor actor, int orderId, UUID fileId) {
        // Reuse the existing READ policy. A ticket can authorize only this specific file.
        var order = orders.get(actor, orderId);
        if (order.files().stream().noneMatch(file -> file.fileId().equals(fileId)))
            throw new FileNotFoundException("Файл не найден.");

        synchronized (tickets) {
            Instant now = clock.instant();
            tickets.values().removeIf(ticket -> !now.isBefore(ticket.expiresAt()));
            // Keep memory bounded even during repeated requests.
            while (tickets.size() >= MAX_TICKETS)
                tickets.remove(tickets.keySet().iterator().next());
            String key;
            do {
                byte[] bytes = new byte[32];
                random.nextBytes(bytes);
                key = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            } while (tickets.containsKey(key));
            tickets.put(key, new Ticket(actor, orderId, fileId, now.plusSeconds(TTL_SECONDS)));
            return new DownloadTicketResponse("/api/v1/orders/downloads/" + key, TTL_SECONDS);
        }
    }

    @Override
    public DownloadFile redeem(String key) {
        if (key == null || !key.matches("[A-Za-z0-9_-]{43}")) throw missing();
        Ticket ticket;
        synchronized (tickets) {
            ticket = tickets.get(key);
            if (ticket == null || !clock.instant().isBefore(ticket.expiresAt())) {
                tickets.remove(key);
                throw missing();
            }
        }
        // HEAD, GET and download retries may all use the same URL within its TTL.
        // Recheck registration and invalidate old roles/identities.
        Actor current = authentication.activeActor(ticket.owner().telegramId());
        if (!current.equals(ticket.owner())) throw new AccessDeniedException("Права пользователя изменились.");
        return orders.download(current, ticket.orderId(), ticket.fileId());
    }

    private FileNotFoundException missing() {
        return new FileNotFoundException("Ссылка отсутствует или истекла. Повторите скачивание в приложении.");
    }
}
