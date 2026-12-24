package com.dtf.bot.printerra.entity;

import com.dtf.bot.printerra.enums.ImageSize;
import jakarta.persistence.*;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "order_images")
@Getter
@Setter
public class OrderImage {

    @Id
    @Column(name = "image_uuid", nullable = false, updatable = false)
    private UUID imageUuid = UUID.randomUUID();

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @NotBlank
    @Column(name = "file_path", nullable = false, length = 512)
    private String filePath;

    @NotBlank
    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "size_type", nullable = false)
    private ImageSize sizeType;

    @NotNull
    @Positive
    @Digits(integer = 8, fraction = 2)
    @Column(name = "width_mm", nullable = false,
            precision = 10, scale = 2)
    private BigDecimal widthMm;

    @NotNull
    @Positive
    @Digits(integer = 8, fraction = 2)
    @Column(name = "height_mm", nullable = false,
            precision = 10, scale = 2)
    private BigDecimal heightMm;
}
