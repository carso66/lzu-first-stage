-- 商品服务建表脚本（H2 内存库与 MySQL 通用语法）
-- 聚合：Category（+ CategoryAttribute 关系）/ AttributeTemplate / Product（+ Sku）
-- 索引原则：按各 Repository 的实际查询条件反推，只保留「有查询支撑」的索引；
-- 唯一索引的左前缀可直接承担等值查询，因此不再重复建单列索引。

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
-- 唯一索引同时承担：同级重名校验（先查 + 409 兜底）与 WHERE parent_id = ? 的等值查询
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
-- 属性池内名称唯一；existsName 走此索引，模糊查询 LIKE '%kw%' 不走索引（故不额外建）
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
-- 同一类目不能重复挂同一属性；左前缀 category_id 直接覆盖 findAttributes / removeAttributes
CREATE UNIQUE INDEX uk_category_attribute ON category_attribute(category_id, attribute_id);
-- 说明：本期没有「按属性反查类目」的仓储方法，故不建 attribute_id 索引；将来加 findByAttributeId 再补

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
-- 唯一需要单独建的复合索引：分页固定按 category_id + status 过滤
CREATE INDEX idx_product_category_status ON product(category_id, status);
-- 说明：status 单列基数只有 3，不建；name 为前置模糊匹配，建了也用不上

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
-- 同一商品下规格不重复；左前缀 product_id 覆盖「按商品加载 SKU」，无需再建 idx_sku_product
CREATE UNIQUE INDEX uk_sku_product_spec ON sku(product_id, spec);
-- 说明：deductStock 走 WHERE id = ? 主键定位，不需要 (id, stock) 复合索引
