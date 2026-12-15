-- 商品服务建表脚本（H2 内存库与 MySQL 通用语法）
-- 聚合：Category（+ CategoryAttribute 关系）/ AttributeTemplate / Product（+ Sku）

DROP TABLE IF EXISTS sku;
DROP TABLE IF EXISTS product;
DROP TABLE IF EXISTS category_attribute;
DROP TABLE IF EXISTS attribute;
DROP TABLE IF EXISTS category;

CREATE TABLE category (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    parent_id BIGINT NOT NULL DEFAULT 0,
    name VARCHAR(64) NOT NULL,
    level INT NOT NULL DEFAULT 1,
    sort INT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    created_at BIGINT,
    updated_at BIGINT,
    version INT NOT NULL DEFAULT 0
);
CREATE INDEX idx_category_parent ON category(parent_id);
-- 同级不重名：先查一次给友好提示，唯一索引兜底 409
CREATE UNIQUE INDEX uk_category_parent_name ON category(parent_id, name);

CREATE TABLE attribute (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(64) NOT NULL,
    options TEXT,
    sku_dimension TINYINT NOT NULL DEFAULT 0,
    created_at BIGINT,
    updated_at BIGINT,
    version INT NOT NULL DEFAULT 0
);
-- 属性池内名称唯一
CREATE UNIQUE INDEX uk_attribute_name ON attribute(name);

CREATE TABLE category_attribute (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT NOT NULL,
    attribute_id BIGINT NOT NULL,
    required_flag TINYINT NOT NULL DEFAULT 0,
    sort INT NOT NULL DEFAULT 0,
    created_at BIGINT,
    updated_at BIGINT,
    version INT NOT NULL DEFAULT 0
);
-- 同一类目不能重复挂同一属性
CREATE UNIQUE INDEX uk_category_attribute ON category_attribute(category_id, attribute_id);
-- 反查：某属性被哪些类目使用
CREATE INDEX idx_category_attribute_attr ON category_attribute(attribute_id);

CREATE TABLE product (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    category_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    attributes TEXT,
    created_at BIGINT,
    updated_at BIGINT,
    version INT NOT NULL DEFAULT 0
);
CREATE INDEX idx_product_category_status ON product(category_id, status);

CREATE TABLE sku (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    spec VARCHAR(128),
    price BIGINT NOT NULL,
    stock INT NOT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    created_at BIGINT,
    updated_at BIGINT,
    version INT NOT NULL DEFAULT 0
);
CREATE INDEX idx_sku_product ON sku(product_id);
-- 同一商品下规格描述不重复
CREATE UNIQUE INDEX uk_sku_product_spec ON sku(product_id, spec);
