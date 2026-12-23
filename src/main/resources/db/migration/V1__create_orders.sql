CREATE TABLE orders (

    order_id INTEGER PRIMARY KEY
        CHECK (order_id BETWEEN 10000 AND 99999),

    phone_number VARCHAR(20) NOT NULL
        CHECK (phone_number ~ '^[+]?[0-9]{7,15}$'),

    pickup_point VARCHAR(20) NOT NULL
        CHECK (pickup_point IN ('IZMAIL', 'MUNCESTI')),

    description TEXT NOT NULL
        CHECK (description ~ '[^[:space:]]'),

    status VARCHAR(20) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'IN_PROGRESS', 'CLOSED'))
);