package com.dtf.bot.printerra.orders.controller;

import com.dtf.bot.printerra.orders.api.DownloadTicketApi;
import com.dtf.bot.printerra.orders.dto.DownloadTicketResponse;
import com.dtf.bot.printerra.orders.model.Actor;
import com.dtf.bot.printerra.orders.model.DownloadFile;
import com.dtf.bot.printerra.orders.exception.FileStorageException;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
public class DownloadTicketController {
    private final DownloadTicketApi tickets;

    public DownloadTicketController(DownloadTicketApi tickets) {
        this.tickets = tickets;
    }

    @PostMapping("/{orderId}/files/{fileId}/download-ticket")
    public ResponseEntity<DownloadTicketResponse> issue(
            @RequestAttribute("authenticatedActor") Actor actor,
            @PathVariable("orderId") int orderId,
            @PathVariable("fileId") UUID fileId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(tickets.issue(actor, orderId, fileId));
    }

    @GetMapping("/downloads/{ticket:[A-Za-z0-9_-]{43}}")
    public ResponseEntity<InputStreamResource> download(@PathVariable("ticket") String ticket) {
        DownloadFile file = tickets.redeem(ticket);
        return ResponseEntity.ok().headers(headers(file)).body(new InputStreamResource(file.stream()));
    }

    @RequestMapping(value = "/downloads/{ticket:[A-Za-z0-9_-]{43}}", method = RequestMethod.HEAD)
    public ResponseEntity<Void> head(@PathVariable("ticket") String ticket) {
        DownloadFile file = tickets.redeem(ticket);
        try (var stream = file.stream()) {
            return ResponseEntity.ok().headers(headers(file)).build();
        } catch (IOException e) {
            throw new FileStorageException("Не удалось закрыть файл");
        }
    }

    @RequestMapping(value = "/downloads/{ticket:[A-Za-z0-9_-]{43}}", method = RequestMethod.OPTIONS)
    public ResponseEntity<Void> options() {
        HttpHeaders headers = new HttpHeaders();
        headers.setAccessControlAllowOrigin("https://web.telegram.org");
        headers.setAccessControlAllowMethods(java.util.List.of(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.OPTIONS));
        headers.setAccessControlAllowHeaders(java.util.List.of("Range"));
        headers.setCacheControl(CacheControl.noStore());
        return ResponseEntity.noContent().headers(headers).build();
    }

    private HttpHeaders headers(DownloadFile file) {
        HttpHeaders headers = new HttpHeaders();
        headers.setCacheControl(CacheControl.noStore());
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentLength(file.sizeBytes());
        var disposition = ContentDisposition.attachment();
        if (StandardCharsets.US_ASCII.newEncoder().canEncode(file.originalName()))
            disposition.filename(file.originalName());
        else
            disposition.filename(file.originalName(), StandardCharsets.UTF_8);
        headers.setContentDisposition(disposition.build());
        headers.setAccessControlAllowOrigin("https://web.telegram.org");
        headers.setAccessControlExposeHeaders(java.util.List.of("Content-Disposition", "Content-Length"));
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("Referrer-Policy", "no-referrer");
        return headers;
    }
}
