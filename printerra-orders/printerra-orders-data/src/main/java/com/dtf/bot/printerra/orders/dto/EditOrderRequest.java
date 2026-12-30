package com.dtf.bot.printerra.orders.dto;

import com.dtf.bot.printerra.orders.enums.OrderCategory;
import com.dtf.bot.printerra.orders.enums.PaymentStatus;
import com.dtf.bot.printerra.orders.enums.PickupPoint;
import com.dtf.bot.printerra.orders.enums.ProductType;

import java.util.List;

/** Null in PATCH means unchanged; required persisted fields remain non-null. */
public record EditOrderRequest(String phone, PickupPoint pickupPoint, String description,
                               OrderCategory category, ProductType productType, String productName, PaymentStatus paymentStatus, List<SizeRequest> sizes) {
    public EditOrderRequest(String phone, PickupPoint pickupPoint, String description,
                            OrderCategory category, ProductType productType, String productName, PaymentStatus paymentStatus) {
        this(phone, pickupPoint, description, category, productType, productName, paymentStatus, null);
    }
}
