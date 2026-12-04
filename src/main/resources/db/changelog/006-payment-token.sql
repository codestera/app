-- The order row commits before the fulfillment workflow authorizes the card.
ALTER TABLE shop_order ALTER COLUMN payment_id DROP NOT NULL;
ALTER TABLE shop_order ALTER COLUMN payment_status DROP NOT NULL;
ALTER TABLE shop_order ADD COLUMN payment_token VARCHAR(200);
