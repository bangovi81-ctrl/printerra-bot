package com.dtf.bot.printerra.orders.service;

import com.dtf.bot.printerra.orders.enums.OrderStatus;
import com.dtf.bot.printerra.orders.enums.PickupPoint;
import com.dtf.bot.printerra.orders.enums.UploadMode;
import com.dtf.bot.printerra.orders.enums.UserRole;
import com.dtf.bot.printerra.orders.exception.AccessDeniedException;
import com.dtf.bot.printerra.orders.model.Actor;
import com.dtf.bot.printerra.orders.model.Order;
import com.dtf.bot.printerra.orders.security.OrderAccessPolicy;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdminOrderPolicyTest {
    @Test void adminCanManageAnyOrderButOtherUsersCannot(){
        var creator=UUID.randomUUID();
        var order=new Order(12345,UUID.randomUUID(),creator,202L,303L,"12345678",PickupPoint.IZMAIL,
                "DTF",OrderStatus.OPEN,UploadMode.SINGLE_IMAGE,1,0,false,Instant.now(),Instant.now(), OrderCategory.TEXTILE, ProductType.MENS_T_SHIRTS, "DTF shirt", PaymentStatus.UNPAID);
        var admin=new Actor(UUID.randomUUID(),101L,UserRole.ADMIN);
        var employee=new Actor(UUID.randomUUID(),404L,UserRole.USER);
        var otherExecutor=new Actor(UUID.randomUUID(),505L,UserRole.EXECUTOR);
        var policy=new OrderAccessPolicy();
        assertDoesNotThrow(()->policy.requireEditor(admin,order));
        assertDoesNotThrow(()->policy.requireExecutor(admin,order));
        assertThrows(AccessDeniedException.class,()->policy.requireEditor(employee,order));
        assertThrows(AccessDeniedException.class,()->policy.requireExecutor(otherExecutor,order));
    }
}
