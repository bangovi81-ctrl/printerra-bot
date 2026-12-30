package com.dtf.bot.printerra.orders.controller;

import com.dtf.bot.printerra.orders.api.InternalOrdersApi;
import com.dtf.bot.printerra.orders.dto.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/orders")
public class InternalOrdersController {
    private final InternalOrdersApi orders;

    public InternalOrdersController(InternalOrdersApi orders) {
        this.orders = orders;
    }

    @PostMapping("/{orderId}/start")
    public StartOrderResponse start(@PathVariable("orderId") int id, @RequestBody StartOrderRequest request) {
        return orders.start(id, request);
    }
}
