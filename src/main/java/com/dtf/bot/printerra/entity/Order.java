package com.dtf.bot.printerra.entity;

import com.dtf.bot.printerra.enums.OrderStatus;
import com.dtf.bot.printerra.enums.PickupPoint;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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

    // NULL допустим только у заказов, существовавших до V4.
    @Positive
    @Column(name = "creator_telegram_id", updatable = false)
    private Long creatorTelegramId;

    @Positive
    @Column(name = "executor_telegram_id", updatable = false)
    private Long executorTelegramId;

    @Column(name = "notification_key", updatable = false, unique = true)
    private UUID notificationKey;

    @OneToMany(
            mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    private List<OrderImage> images = new ArrayList<>();

    @OneToOne(mappedBy = "order", cascade = CascadeType.ALL,
            orphanRemoval = true)
    private OrderFile otherFile;

    public void setOtherFile(OrderFile file) {
        if (file != null && !images.isEmpty()) {
            throw new IllegalStateException("Нельзя смешивать типы вложений");
        }
        if (otherFile != null) {
            otherFile.setOrder(null);
        }
        otherFile = file;
        if (file != null) {
            file.setOrder(this);
        }
    }

    @AssertTrue(message = "Заказ должен содержать изображения или один другой файл")
    public boolean isAttachmentValid() {
        return (otherFile == null) != images.isEmpty();
    }

    public void addImage(OrderImage image) {
        if (otherFile != null) {
            throw new IllegalStateException("Нельзя смешивать типы вложений");
        }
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
