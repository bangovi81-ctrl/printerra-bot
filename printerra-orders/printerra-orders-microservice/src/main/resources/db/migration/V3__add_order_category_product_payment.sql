-- Existing orders have no historical product/payment metadata. Preserve them without inventing facts.
ALTER TABLE orders
    ADD COLUMN category VARCHAR(16) NOT NULL DEFAULT 'UNSPECIFIED',
    ADD COLUMN product_type VARCHAR(40) NOT NULL DEFAULT 'UNSPECIFIED',
    ADD COLUMN product_name VARCHAR(255) NOT NULL DEFAULT '',
    ADD COLUMN payment_status VARCHAR(16) NOT NULL DEFAULT 'UNSPECIFIED';

ALTER TABLE orders
    ADD CONSTRAINT orders_category_product_check CHECK (
        (category = 'UNSPECIFIED' AND product_type = 'UNSPECIFIED' AND product_name = '')
        OR (category = 'TEXTILE' AND product_type IN ('CHILDRENS_T_SHIRTS', 'UMBRELLAS', 'JACKETS', 'VESTS', 'SHOPPER_BAGS', 'BAGS_BACKPACKS', 'THERMAL_UNDERWEAR', 'APRONS', 'SHORTS', 'TROUSERS', 'WOMENS_T_SHIRTS', 'MENS_T_SHIRTS', 'HOODIES', 'SWEATSHIRTS', 'CAPS') AND length(btrim(product_name)) > 0)
        OR (category = 'SUBLIMATION' AND product_type IN ('BOTTLES', 'MUGS', 'PILLOWCASES', 'PENS', 'THERMAL_MUGS', 'THERMOSES', 'PHOTO_STONES', 'PHOTO_CRYSTALS', 'KEYCHAINS', 'PUZZLES', 'MICE_MOUSEPADS', 'PHOTO_FRAMES', 'SUBLIMATION_PAPER', 'PLAQUES', 'ALUMINIUM_BOARDS', 'PLATES', 'CLOCKS') AND length(btrim(product_name)) > 0)
    ),
    ADD CONSTRAINT orders_payment_status_check CHECK (payment_status IN ('PAID','UNPAID','UNSPECIFIED'));

-- New inserts must supply all four fields explicitly. Only existing rows retain legacy sentinels.
ALTER TABLE orders
    ALTER COLUMN category DROP DEFAULT,
    ALTER COLUMN product_type DROP DEFAULT,
    ALTER COLUMN product_name DROP DEFAULT,
    ALTER COLUMN payment_status DROP DEFAULT;
