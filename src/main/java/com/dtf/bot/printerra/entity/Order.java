package com.dtf.bot.printerra.entity;

import com.dtf.bot.printerra.enums.OrderStatus;
import com.dtf.bot.printerra.enums.PickupPoint;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="orders")
@Getter
@Setter
public class Order {
    @Id
    @NotNull
    @Min(10000)
    @Max(99999)
    @Column(name = "order_id")
    private Integer orderId;

    @NotBlank
    @Column(name = "phone_number", nullable = false, length = 20)
    private String phoneNumber;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "pickup_point", nullable = false)
    private PickupPoint pickupPoint;

    @NotBlank
    @Column(name = "description", nullable = false,
            columnDefinition = "TEXT")
    private String description;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private OrderStatus status = OrderStatus.OPEN;

    @Size(min = 1)
    @OneToMany(
            mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    private List<OrderImage> images = new ArrayList<>();

    public void addImage(OrderImage image) {
        images.add(image);
        image.setOrder(this);
    }

    public void removeImage(OrderImage image) {
        if (images.size() <= 1) {
            throw new IllegalStateException(
                    "Заказ должен содержать минимум одно изображение"
            );
        }

        if (images.remove(image)) {
            image.setOrder(null);
        }
    }
}
