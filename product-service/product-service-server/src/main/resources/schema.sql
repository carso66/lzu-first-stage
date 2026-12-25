DROP TABLE IF EXISTS stock_deduction;
DROP TABLE IF EXISTS sku;
DROP TABLE IF EXISTS product;
DROP TABLE IF EXISTS attribute_template;
DROP TABLE IF EXISTS category;

CREATE TABLE category (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    parent_id BIGINT NOT NULL DEFAULT 0,
    name VARCHAR(64) NOT NULL,
    level INT DEFAULT 1,
    sort INT DEFAULT 0,
    status TINYINT DEFAULT 1,
    created_at BIGINT,
    updated_at BIGINT,
    version INT DEFAULT 0
);
CREATE INDEX idx_category_parent ON category(parent_id);
CREATE UNIQUE INDEX uk_category_parent_name
ON category(parent_id, name);

CREATE TABLE attribute_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT NOT NULL,
    name VARCHAR(64) NOT NULL,
    options TEXT,
    sku_dimension TINYINT DEFAULT 0,
    required_flag TINYINT DEFAULT 0,
    created_at BIGINT,
    updated_at BIGINT,
    version INT DEFAULT 0
);
CREATE INDEX idx_attribute_category ON attribute_template(category_id);
CREATE UNIQUE INDEX uk_attribute_category_name
ON attribute_template(category_id, name);

CREATE TABLE product (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    seller_id BIGINT,
    category_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    attributes TEXT,
    created_at BIGINT,
    updated_at BIGINT,
    version INT DEFAULT 0
);
CREATE INDEX idx_product_category_status ON product(category_id, status);

CREATE TABLE sku (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    spec VARCHAR(128),
    price BIGINT NOT NULL,
    stock INT NOT NULL,
    status TINYINT DEFAULT 1,
    created_at BIGINT,
    updated_at BIGINT,
    version INT DEFAULT 0
);
CREATE INDEX idx_sku_product ON sku(product_id);

CREATE TABLE IF NOT EXISTS stock_deduction (
    deduct_request_id VARCHAR(128) NOT NULL PRIMARY KEY,
    sku_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    account_id BIGINT NOT NULL,
    buyer_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL,
    created_at BIGINT NOT NULL,
    updated_at BIGINT NOT NULL
);
