-- Card authorization, one label per order, and one delivery per channel.
-- The charge commits with the order. Capture happens when the warehouse ships.

CREATE TABLE card_charge (
    id VARCHAR(36) PRIMARY KEY,
    email VARCHAR(200) NOT NULL,
    idempotency_key VARCHAR(200) NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(16) NOT NULL,
    UNIQUE (email, idempotency_key)
);

CREATE TABLE shipment (
    order_id VARCHAR(36) PRIMARY KEY,
    speed VARCHAR(16) NOT NULL,
    tracking_number VARCHAR(32) NOT NULL,
    recipient_name VARCHAR(200) NOT NULL,
    line1 VARCHAR(200) NOT NULL,
    city VARCHAR(100) NOT NULL,
    region VARCHAR(100) NOT NULL,
    postal_code VARCHAR(20) NOT NULL
);

CREATE TABLE notification_delivery (
    order_id VARCHAR(36) NOT NULL,
    channel VARCHAR(8) NOT NULL,
    kind VARCHAR(32) NOT NULL,
    destination VARCHAR(200) NOT NULL,
    body TEXT NOT NULL,
    PRIMARY KEY (order_id, channel, kind)
);

ALTER TABLE shop_order ADD COLUMN payment_id VARCHAR(36) NOT NULL;
ALTER TABLE shop_order ADD COLUMN payment_status VARCHAR(16) NOT NULL;
ALTER TABLE shop_order ADD COLUMN phone VARCHAR(32);
ALTER TABLE shop_order ADD COLUMN ship_name VARCHAR(200) NOT NULL;
ALTER TABLE shop_order ADD COLUMN ship_line1 VARCHAR(200) NOT NULL;
ALTER TABLE shop_order ADD COLUMN ship_city VARCHAR(100) NOT NULL;
ALTER TABLE shop_order ADD COLUMN ship_region VARCHAR(100) NOT NULL;
ALTER TABLE shop_order ADD COLUMN ship_postal VARCHAR(20) NOT NULL;
ALTER TABLE shop_order ADD COLUMN tracking_number VARCHAR(32);
