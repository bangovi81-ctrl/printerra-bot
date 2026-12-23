CREATE TABLE order_images (

    image_uuid UUID PRIMARY KEY,

    order_id INTEGER NOT NULL,

    file_path VARCHAR(512) NOT NULL
        CHECK (file_path ~ '[^[:space:]]'),

    size_type VARCHAR(10) NOT NULL
        CHECK (size_type IN ('A3', 'A4', 'A5', 'A6', 'CUSTOM')),

    width_mm DECIMAL(10, 2) NOT NULL
        CHECK (width_mm > 0),

    height_mm DECIMAL(10, 2) NOT NULL
        CHECK (height_mm > 0),

    CONSTRAINT fk_order_images_order
        FOREIGN KEY (order_id)
        REFERENCES orders(order_id)
        ON DELETE CASCADE,

    CONSTRAINT chk_standard_image_size
        CHECK (
            size_type = 'CUSTOM'
            OR (size_type = 'A3' AND width_mm = 297 AND height_mm = 420)
            OR (size_type = 'A4' AND width_mm = 210 AND height_mm = 297)
            OR (size_type = 'A5' AND width_mm = 148 AND height_mm = 210)
            OR (size_type = 'A6' AND width_mm = 105 AND height_mm = 148)
        )
);

CREATE INDEX idx_order_images_order_id
    ON order_images(order_id);