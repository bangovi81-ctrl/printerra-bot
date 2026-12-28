CREATE TABLE orders (
    order_id INTEGER PRIMARY KEY CHECK (order_id BETWEEN 10000 AND 99999),
    creation_event_id UUID NOT NULL UNIQUE,
    creator_user_id UUID NOT NULL,
    creator_telegram_id BIGINT NOT NULL CHECK (creator_telegram_id > 0),
    executor_telegram_id BIGINT NOT NULL CHECK (executor_telegram_id > 0),
    phone VARCHAR(16) NOT NULL CHECK (phone ~ '^[+]?[0-9]{7,15}$'),
    pickup_point VARCHAR(16) NOT NULL CHECK (pickup_point IN ('IZMAIL','MUNCESTI')),
    description VARCHAR(4000) NOT NULL CHECK (length(trim(description)) > 0),
    status VARCHAR(16) NOT NULL CHECK (status IN ('OPEN','IN_PROGRESS','CLOSED')),
    upload_mode VARCHAR(24) NOT NULL CHECK (upload_mode IN ('SINGLE_IMAGE','MULTIPLE_IMAGES','OTHER')),
    file_count INTEGER NOT NULL CHECK (file_count BETWEEN 1 AND 100),
    version BIGINT NOT NULL CHECK (version >= 0),
    callback_started BOOLEAN NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CHECK ((upload_mode='MULTIPLE_IMAGES' AND file_count>=2)
        OR (upload_mode IN ('SINGLE_IMAGE','OTHER') AND file_count=1))
);

CREATE TABLE order_files (
    file_id UUID PRIMARY KEY,
    order_id INTEGER NOT NULL REFERENCES orders(order_id) ON DELETE CASCADE,
    file_index INTEGER NOT NULL CHECK (file_index >= 0),
    storage_path VARCHAR(100) NOT NULL UNIQUE,
    original_name VARCHAR(255) NOT NULL CHECK (length(trim(original_name))>0),
    size_bytes BIGINT NOT NULL CHECK (size_bytes>0),
    print_size VARCHAR(64) NOT NULL CHECK (
      print_size IN ('A3','A4','A5','A6','NOT_APPLICABLE')
      OR print_size ~ '^CUSTOM:[1-9][0-9]{0,6}x[1-9][0-9]{0,6}$'),
    UNIQUE(order_id,file_index)
);
CREATE INDEX orders_status_created_idx ON orders(status, created_at DESC, order_id DESC);
CREATE INDEX orders_created_idx ON orders(created_at DESC, order_id DESC);
