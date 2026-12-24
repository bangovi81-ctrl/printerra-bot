package com.dtf.bot.printerra.repository;

import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.enums.OrderStatus;
import jakarta.persistence.LockModeType;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface OrderRepository
        extends JpaRepository<Order, Integer> {

    @Override
    @EntityGraph(attributePaths = "images")
    @NonNull
    Optional<Order> findById(@NonNull Integer orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Order> findByOrderId(Integer orderId);

    Page<Order> findByStatus(
            OrderStatus status,
            Pageable pageable
    );
}
