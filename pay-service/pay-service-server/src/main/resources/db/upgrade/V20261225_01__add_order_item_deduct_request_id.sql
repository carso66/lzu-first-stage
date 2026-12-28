-- 手工增量脚本，不由应用自动执行；仅用于尚无此列的既有 Pay 库。
-- 执行前备份并检查 INFORMATION_SCHEMA.COLUMNS，已存在此列时不要重复执行。
-- 历史无编号扣减无法安全推导原始编号，保留 NULL，由人工核对；禁止自动生成新编号回补。
-- 不含 DROP TABLE，不重建或清空已有订单和明细。
ALTER TABLE order_item ADD COLUMN deduct_request_id VARCHAR(128) NULL;
