CREATE SCHEMA IF NOT EXISTS gateway;

CREATE TABLE gateway.gateway_authorization (
    id VARCHAR(64) PRIMARY KEY,
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,
    amount INTEGER NOT NULL,
    currency VARCHAR(3) NOT NULL,
    payment_method VARCHAR(200) NOT NULL,
    status VARCHAR(32) NOT NULL,
    http_status INTEGER NOT NULL,
    body TEXT NOT NULL
);
