CREATE TABLE product (
    sku VARCHAR(64) PRIMARY KEY,
    product_type VARCHAR(32) NOT NULL,
    name VARCHAR(200) NOT NULL UNIQUE,
    price_amount NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    category VARCHAR(80) NOT NULL,
    weight_grams INTEGER NOT NULL,
    author VARCHAR(200),
    isbn VARCHAR(32),
    warranty_months INTEGER
);

CREATE TABLE product_tag (
    sku VARCHAR(64) NOT NULL REFERENCES product (sku),
    tag VARCHAR(80) NOT NULL,
    PRIMARY KEY (sku, tag)
);

CREATE TABLE stock (
    sku VARCHAR(64) PRIMARY KEY REFERENCES product (sku),
    quantity INTEGER NOT NULL CHECK (quantity >= 0)
);

CREATE TABLE customer_account (
    email VARCHAR(200) PRIMARY KEY
);

CREATE TABLE shop_order (
    id VARCHAR(36) PRIMARY KEY,
    email VARCHAR(200) NOT NULL,
    speed VARCHAR(16) NOT NULL,
    status VARCHAR(16) NOT NULL,
    shipping_fee NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    receipt TEXT NOT NULL,
    receipt_sent BOOLEAN NOT NULL,
    placed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE order_line (
    order_id VARCHAR(36) NOT NULL REFERENCES shop_order (id),
    line_no INTEGER NOT NULL,
    sku VARCHAR(64) NOT NULL,
    name VARCHAR(200) NOT NULL,
    quantity INTEGER NOT NULL,
    list_price NUMERIC(12, 2) NOT NULL,
    sale_price NUMERIC(12, 2) NOT NULL,
    PRIMARY KEY (order_id, line_no)
);

CREATE TABLE fulfillment_job (
    order_id VARCHAR(36) PRIMARY KEY REFERENCES shop_order (id),
    dock_rank INTEGER NOT NULL,
    sequence_no BIGINT NOT NULL,
    shipped BOOLEAN NOT NULL
);

CREATE TABLE receipt_outbox (
    order_id VARCHAR(36) PRIMARY KEY REFERENCES shop_order (id),
    sequence_no BIGINT NOT NULL,
    sent BOOLEAN NOT NULL
);
