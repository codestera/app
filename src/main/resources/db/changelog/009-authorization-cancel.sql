-- An approved authorization whose order transaction rolled back. The row is
-- written in its own transaction, then cancel:{chargeId} is retried until
-- cancelled_at is set. The stock lock is not held across that HTTP call.
CREATE TABLE authorization_cancel (
    charge_id VARCHAR(64) PRIMARY KEY,
    requested_at TIMESTAMPTZ NOT NULL,
    cancelled_at TIMESTAMPTZ
);
CREATE INDEX authorization_cancel_pending_idx ON authorization_cancel (requested_at) WHERE cancelled_at IS NULL;
