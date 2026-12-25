-- Legacy orders have no recoverable Telegram creator ID.
ALTER TABLE orders
    ADD COLUMN creator_telegram_id BIGINT,
    ADD COLUMN executor_telegram_id BIGINT,
    ADD COLUMN notification_key UUID;

ALTER TABLE orders
    ADD CONSTRAINT uq_orders_notification_key UNIQUE (notification_key),
    ADD CONSTRAINT chk_orders_notification_metadata CHECK (
        (creator_telegram_id IS NULL AND executor_telegram_id IS NULL AND notification_key IS NULL)
        OR
        (creator_telegram_id IS NOT NULL AND creator_telegram_id > 0
         AND executor_telegram_id IS NOT NULL AND executor_telegram_id > 0
         AND notification_key IS NOT NULL)
    );
