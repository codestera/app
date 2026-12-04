-- The list query sorts on placed_at. The claim lookup by order id is not the primary key.
-- The drain queries only want the unfinished rows.
CREATE INDEX shop_order_placed_at_idx ON shop_order (placed_at);
CREATE INDEX checkout_claim_order_id_idx ON checkout_claim (order_id);
CREATE INDEX fulfillment_job_open_idx ON fulfillment_job (order_id) WHERE shipped = false AND blocked = false;
CREATE INDEX receipt_outbox_unsent_idx ON receipt_outbox (sequence_no, order_id) WHERE sent = false;
