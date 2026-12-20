-- 仅供维护已有 MySQL 库时使用。先确认库中没有 seller_id，再由库管理员执行一次。
-- 本地 H2 已由 schema.sql 建表，不运行本文件。
ALTER TABLE product ADD COLUMN seller_id BIGINT NULL AFTER name;

-- 对旧商品，确认真实卖家档案 ID 后再回填，禁止按账号 ID 猜测归属。
-- 未回填的商品无法通过卖家的上下架校验。
