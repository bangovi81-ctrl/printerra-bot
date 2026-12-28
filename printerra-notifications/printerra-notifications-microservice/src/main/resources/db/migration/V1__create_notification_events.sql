CREATE TABLE notification_events (
    event_id UUID PRIMARY KEY,
    order_id INTEGER NOT NULL CHECK (order_id BETWEEN 10000 AND 99999),
    event_type VARCHAR(32) NOT NULL CHECK (event_type IN ('ORDER_CREATED', 'ORDER_CLOSED')),
    recipient_telegram_id BIGINT NOT NULL CHECK (recipient_telegram_id > 0),
    status VARCHAR(16) NOT NULL CHECK (status IN ('PENDING', 'SENDING', 'SENT', 'FAILED')),
    attempts INTEGER NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    next_attempt_at TIMESTAMPTZ,
    lease_token UUID,
    lease_until TIMESTAMPTZ,
    sent_at TIMESTAMPTZ,
    telegram_message_id INTEGER CHECK (telegram_message_id > 0),
    error_code VARCHAR(80),
    CHECK ((lease_token IS NULL) = (lease_until IS NULL)),
    CHECK ((status = 'SENDING') = (lease_token IS NOT NULL)),
    CHECK ((status IN ('PENDING', 'SENDING')) = (next_attempt_at IS NOT NULL)),
    CHECK ((sent_at IS NULL) = (telegram_message_id IS NULL)),
    CHECK ((status = 'SENT') = (sent_at IS NOT NULL))
);

CREATE INDEX notification_events_due_idx
    ON notification_events (next_attempt_at, created_at, event_id) WHERE status = 'PENDING';

CREATE INDEX notification_events_lease_idx
    ON notification_events (lease_until) WHERE status = 'SENDING';
