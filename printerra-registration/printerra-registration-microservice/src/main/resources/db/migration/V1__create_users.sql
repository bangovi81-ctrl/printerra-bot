CREATE TABLE users (
    user_id UUID PRIMARY KEY,
    telegram_id BIGINT NOT NULL UNIQUE CHECK (telegram_id > 0),
    first_name VARCHAR(255) NOT NULL CHECK (length(trim(first_name)) > 0),
    last_name VARCHAR(255),
    username VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
