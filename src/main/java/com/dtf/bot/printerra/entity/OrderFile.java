package com.dtf.bot.printerra.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "order_files")
@Getter
@Setter
public class OrderFile {
    @Id
    @Column(name = "file_uuid", nullable = false, updatable = false)
    private UUID fileUuid;

    @NotNull
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    @NotBlank
    @Column(name = "file_path", nullable = false, length = 512)
    private String filePath;

    @NotBlank
    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;
}
