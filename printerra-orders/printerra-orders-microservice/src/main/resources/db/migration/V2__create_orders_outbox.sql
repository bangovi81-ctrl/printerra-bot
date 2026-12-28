-- No foreign key to orders: retain committed events even when an order is deleted.
CREATE TABLE orders_outbox (
    event_id UUID PRIMARY KEY,
    order_id INTEGER NOT NULL CHECK (order_id BETWEEN 10000 AND 99999),
    event_type VARCHAR(32) NOT NULL CHECK (event_type IN ('ORDER_CREATED','ORDER_CLOSED')),
    recipient_telegram_id BIGINT NOT NULL CHECK (recipient_telegram_id > 0),
    status VARCHAR(16) NOT NULL CHECK (status IN ('PENDING','SENDING','DELIVERED','FAILED')),
    attempts INTEGER NOT NULL DEFAULT 0 CHECK (attempts>=0),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    next_attempt_at TIMESTAMPTZ,
    lease_token UUID,
    lease_until TIMESTAMPTZ,
    delivered_at TIMESTAMPTZ,
    error_code VARCHAR(80),
    CHECK ((lease_token IS NULL) = (lease_until IS NULL)),
    CHECK ((status='SENDING') = (lease_token IS NOT NULL)),
    CHECK ((status IN ('PENDING','SENDING')) = (next_attempt_at IS NOT NULL)),
    CHECK ((status='DELIVERED') = (delivered_at IS NOT NULL))
);
CREATE INDEX orders_outbox_due_idx ON orders_outbox(next_attempt_at,created_at) WHERE status='PENDING';
CREATE INDEX orders_outbox_lease_idx ON orders_outbox(lease_until) WHERE status='SENDING';
