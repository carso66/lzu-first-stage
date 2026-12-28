-- Initial schema for a new mall_trade database. No DROP statements.
CREATE TABLE orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(64) NOT NULL,
    account_id BIGINT NOT NULL,
    buyer_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'CREATED',
    amount BIGINT NOT NULL,
    stock_restore_status VARCHAR(16) NOT NULL DEFAULT 'NONE',
    created_at BIGINT,
    updated_at BIGINT,
    version INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE UNIQUE INDEX uk_orders_no ON orders(order_no);
CREATE INDEX idx_orders_buyer_status ON orders(buyer_id, status);
CREATE INDEX idx_orders_account_time ON orders(account_id, created_at, id);

CREATE TABLE order_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(64) NOT NULL,
    sku_id BIGINT NOT NULL,
    product_name VARCHAR(128),
    price BIGINT NOT NULL,
    quantity INT NOT NULL,
    amount BIGINT NOT NULL,
    created_at BIGINT,
    updated_at BIGINT,
    version INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE INDEX idx_order_item_order ON order_item(order_no);

CREATE TABLE payment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_no VARCHAR(64) NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    amount BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'INIT',
    idempotent_key VARCHAR(128),
    created_at BIGINT,
    updated_at BIGINT,
    version INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE UNIQUE INDEX uk_payment_no ON payment(payment_no);
CREATE UNIQUE INDEX uk_payment_order ON payment(order_no);
