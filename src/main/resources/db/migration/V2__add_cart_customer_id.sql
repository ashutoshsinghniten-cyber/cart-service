ALTER TABLE carts ADD COLUMN customer_id BIGINT NOT NULL DEFAULT 0;
ALTER TABLE carts ADD INDEX idx_carts_customer_id (customer_id);
