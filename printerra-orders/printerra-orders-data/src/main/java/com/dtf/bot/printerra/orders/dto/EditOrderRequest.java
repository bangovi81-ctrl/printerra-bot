package com.dtf.bot.printerra.orders.dto;
import com.dtf.bot.printerra.orders.enums.PickupPoint;
/** Null in PATCH means unchanged; required persisted fields remain non-null. */
public record EditOrderRequest(String phone, PickupPoint pickupPoint, String description) {}
