-- One row per shopper and idempotency key, written in the checkout transaction
-- before stock is reserved. A replay finds this row and does not reserve again.
CREATE TABLE checkout_claim (
    email VARCHAR(200) NOT NULL,
    idempotency_key VARCHAR(200) NOT NULL,
    cart_id VARCHAR(64) NOT NULL,
    speed VARCHAR(16) NOT NULL,
    order_id VARCHAR(36) NOT NULL,
    PRIMARY KEY (email, idempotency_key)
);
