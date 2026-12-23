package com.dtf.bot.printerra.repository;

import com.dtf.bot.printerra.entity.OrderImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderImageRepository
        extends JpaRepository<OrderImage, UUID> {

    List<OrderImage> findAllByOrder_OrderId(Integer orderId);

    Optional<OrderImage> findByImageUuidAndOrder_OrderId(
            UUID imageUuid, Integer orderId);

    long countByOrder_OrderId(Integer orderId);
}
