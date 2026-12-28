-- Select the assigned Product database before running this script.
-- For a fresh database. Existing tables are not altered or dropped.

CREATE TABLE IF NOT EXISTS category (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    parent_id BIGINT NOT NULL DEFAULT 0,
    name VARCHAR(64) NOT NULL,
    level INT DEFAULT 1,
    sort INT DEFAULT 0,
    status TINYINT DEFAULT 1,
    created_at BIGINT,
    updated_at BIGINT,
    version INT DEFAULT 0,
    KEY idx_category_parent (parent_id),
    UNIQUE KEY uk_category_parent_name (parent_id, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS attribute_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT NOT NULL,
    name VARCHAR(64) NOT NULL,
    options TEXT,
    sku_dimension TINYINT DEFAULT 0,
    required_flag TINYINT DEFAULT 0,
    created_at BIGINT,
    updated_at BIGINT,
    version INT DEFAULT 0,
    KEY idx_attribute_category (category_id),
    UNIQUE KEY uk_attribute_category_name (category_id, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS product (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    seller_id BIGINT,
    category_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    attributes TEXT,
    created_at BIGINT,
    updated_at BIGINT,
    version INT DEFAULT 0,
    KEY idx_product_category_status (category_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sku (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    spec VARCHAR(128),
    price BIGINT NOT NULL,
    stock INT NOT NULL,
    status TINYINT DEFAULT 1,
    created_at BIGINT,
    updated_at BIGINT,
    version INT DEFAULT 0,
    KEY idx_sku_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS stock_deduction (
    deduct_request_id VARCHAR(128) NOT NULL PRIMARY KEY,
    sku_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    account_id BIGINT NOT NULL,
    buyer_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL,
    created_at BIGINT NOT NULL,
    updated_at BIGINT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
