-- 仅供可丢弃的本地 H2/隔离测试库初始化；持久环境不能直接执行本重建脚本。
DROP TABLE IF EXISTS sku;
DROP TABLE IF EXISTS product;
DROP TABLE IF EXISTS attribute_template;
DROP TABLE IF EXISTS category;

CREATE TABLE category (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    parent_id BIGINT NOT NULL DEFAULT 0,  -- 父编号不能为空，顶级类目同一使用 0
    name VARCHAR(64) NOT NULL,
    level INT DEFAULT 1,
    sort INT DEFAULT 0,
    status TINYINT DEFAULT 1,
    created_at BIGINT,
    updated_at BIGINT,
    version INT DEFAULT 0
);
CREATE INDEX idx_category_parent ON category(parent_id);

-- 同一父类目下名称唯一；不同父类目允许使用相同名称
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

-- 同类目属性名唯一，不同类目的模板允许同名；用于兜底并发新增冲突。
CREATE UNIQUE INDEX uk_attribute_category_name ON attribute_template(category_id, name);

CREATE TABLE product (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    category_id BIGINT NOT NULL,
    -- 商品归属必须明确，不默认填账号编号或某个固定卖家。
    seller_id BIGINT NOT NULL,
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
