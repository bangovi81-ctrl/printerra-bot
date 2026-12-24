-- Старые файлы остаются доступными под сохранённым UUID-именем.
ALTER TABLE order_images ADD COLUMN original_filename VARCHAR(255);
UPDATE order_images SET original_filename = regexp_replace(file_path, '^.*/', '');
ALTER TABLE order_images ALTER COLUMN original_filename SET NOT NULL;
ALTER TABLE order_images ADD CONSTRAINT chk_order_images_filename
    CHECK (original_filename ~ '[^[:space:]]');

-- Ровно один произвольный файл без размера печати на заказ.
CREATE TABLE order_files (
    file_uuid UUID PRIMARY KEY,
    order_id INTEGER NOT NULL UNIQUE REFERENCES orders(order_id) ON DELETE CASCADE,
    file_path VARCHAR(512) NOT NULL CHECK (file_path ~ '[^[:space:]]'),
    original_filename VARCHAR(255) NOT NULL CHECK (original_filename ~ '[^[:space:]]')
);
