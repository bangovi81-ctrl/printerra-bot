package com.dtf.bot.printerra.orders.controller;

import com.dtf.bot.printerra.orders.api.OrdersApi;
import com.dtf.bot.printerra.orders.dto.*;
import com.dtf.bot.printerra.orders.enums.OrderStatus;
import com.dtf.bot.printerra.orders.exception.InvalidOrderException;
import com.dtf.bot.printerra.orders.model.*;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequestMapping("/api/v1/orders")
public class OrdersController {
    private final OrdersApi orders;

    public OrdersController(OrdersApi orders) {
        this.orders = orders;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<OrderResponse> create(@RequestAttribute("authenticatedActor") Actor actor,
                                                @RequestPart("metadata") CreateOrderRequest request,
                                                @RequestPart("files") List<MultipartFile> parts) {
        List<UploadPart> files = parts.stream().map(f -> new UploadPart(f.getOriginalFilename(), f.getSize(), f::getInputStream)).toList();
        var response = orders.create(actor, request, files);
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).body(response);
    }

    @GetMapping
    public ResponseEntity<OrderPageResponse> list(@RequestAttribute("authenticatedActor") Actor actor,
                                                  @RequestParam(name = "status", defaultValue = "ALL") String status,
                                                  @RequestParam(name = "page", defaultValue = "0") int page) {
        OrderStatus filter;
        try {
            filter = "ALL".equals(status) ? null : OrderStatus.valueOf(status);
        } catch (IllegalArgumentException ex) {
            throw new InvalidOrderException("Допустимые фильтры: ALL, OPEN, IN_PROGRESS, CLOSED");
        }
        return noStore(orders.list(actor, filter, page));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> get(@RequestAttribute("authenticatedActor") Actor actor,
                                             @PathVariable("orderId") int id) {
        return noStore(orders.get(actor, id));
    }

    @PatchMapping("/{orderId}")
    public ResponseEntity<OrderResponse> edit(@RequestAttribute("authenticatedActor") Actor actor,
                                              @PathVariable("orderId") int id, @RequestBody EditOrderRequest request) {
        return noStore(orders.edit(actor, id, request));
    }

    @PatchMapping("/{orderId}/status")
    public ResponseEntity<OrderResponse> status(@RequestAttribute("authenticatedActor") Actor actor,
                                                @PathVariable("orderId") int id, @RequestBody StatusRequest request) {
        return noStore(orders.changeStatus(actor, id, request));
    }

    @DeleteMapping("/{orderId}")
    public ResponseEntity<Void> delete(@RequestAttribute("authenticatedActor") Actor actor,
                                       @PathVariable("orderId") int id) {
        orders.delete(actor, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{orderId}/files/{fileId}")
    public ResponseEntity<InputStreamResource> download(@RequestAttribute("authenticatedActor") Actor actor,
                                                        @PathVariable("orderId") int id, @PathVariable("fileId") UUID fileId) {
        DownloadFile file = orders.download(actor, id, fileId);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.originalName(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.APPLICATION_OCTET_STREAM).contentLength(file.sizeBytes())
                .body(new InputStreamResource(file.stream()));
    }

    private <T> ResponseEntity<T> noStore(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
