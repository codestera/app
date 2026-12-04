CREATE TABLE checkout_pending (
    charge_id VARCHAR(64) PRIMARY KEY,
    email VARCHAR(200) NOT NULL,
    idempotency_key VARCHAR(200) NOT NULL,
    cart_id VARCHAR(64) NOT NULL,
    speed VARCHAR(16) NOT NULL,
    payment_token VARCHAR(200) NOT NULL,
    phone VARCHAR(32),
    ship_name VARCHAR(200) NOT NULL,
    ship_line1 VARCHAR(200) NOT NULL,
    ship_city VARCHAR(100) NOT NULL,
    ship_region VARCHAR(100) NOT NULL,
    ship_postal VARCHAR(20) NOT NULL,
    lines_json TEXT NOT NULL
);
