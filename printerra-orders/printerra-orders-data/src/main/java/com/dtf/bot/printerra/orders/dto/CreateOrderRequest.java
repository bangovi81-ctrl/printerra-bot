package com.dtf.bot.printerra.orders.dto;

import com.dtf.bot.printerra.orders.enums.*;

import java.util.List;

public record CreateOrderRequest(Integer orderId, String phone, PickupPoint pickupPoint,
                                 String description, UploadMode uploadMode, Integer fileCount, List<SizeRequest> sizes,
                                 OrderCategory category, ProductType productType, String productName, PaymentStatus paymentStatus) {}
