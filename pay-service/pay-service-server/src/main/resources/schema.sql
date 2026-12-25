-- 仅供空库或可丢弃的本地 H2 初始化；包含 DROP TABLE，不能用于保留数据的升级。
DROP TABLE IF EXISTS payment;
DROP TABLE IF EXISTS order_item;
DROP TABLE IF EXISTS orders;

CREATE TABLE orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(64) NOT NULL,
    buyer_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'CREATED',
    amount BIGINT NOT NULL,
    created_at BIGINT,
    updated_at BIGINT,
    version INT DEFAULT 0
);
CREATE UNIQUE INDEX uk_orders_no ON orders(order_no);
CREATE INDEX idx_orders_buyer_status ON orders(buyer_id, status);

CREATE TABLE order_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(64) NOT NULL,
    sku_id BIGINT NOT NULL,
    product_name VARCHAR(128),
    price BIGINT NOT NULL,
    quantity INT NOT NULL,
    amount BIGINT NOT NULL,
    deduct_request_id VARCHAR(128),
    created_at BIGINT,
    updated_at BIGINT,
    version INT DEFAULT 0
);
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
);
CREATE UNIQUE INDEX uk_payment_no ON payment(payment_no);
CREATE UNIQUE INDEX uk_payment_order ON payment(order_no);
