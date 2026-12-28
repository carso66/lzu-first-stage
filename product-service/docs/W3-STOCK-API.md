# W3 Pay 接入 Product 库存扣减与回补

本版在原 Product 代码上新增回补与编号幂等能力。已执行 Product 全模块 Maven clean test，180 项通过，0 失败，0 错误，其中新增 9 项 H2 HTTP 补偿测试和 2 项记录转换器测试。并发回补、重复扣减、跨商品编号冲突及事务回滚已实测。MySQL 和与 Pay 真机联调待双方验证。运行中的旧实例需部署本版后才能使用新协议。

## 1. 依赖与环境

服务发现名称为 product-service。双方核对 Nacos 地址、命名空间、分组、可达实例 IP 和端口。历史联调使用命名空间 220250946261、分组 LZU_LOCAL，实际按本轮环境确认。

请求带 Content-Type 为 application/json，以及 Authorization 为 Bearer 加买家 Token。User 的身份映射版本要求为 BUYER 的 userId 对应 buyerId，accountId 对应账号编号。W1 修复来自提交 67c1e0e / PR #89。更新后重新登录。Pay 在下单前核对买家所属账号及实时启用状态，透传该买家令牌。

## 2. 扣减与回补

```http
POST /internal/skus/101/deduct
Content-Type: application/json
Authorization: Bearer <buyer-token>

{"quantity":2,"deductRequestId":"ORDER20261224001-SKU101"}
```

```http
POST /internal/skus/101/restore
Content-Type: application/json
Authorization: Bearer <buyer-token>

{"quantity":2,"deductRequestId":"ORDER20261224001-SKU101"}
```

quantity 是正整数。deductRequestId 只允许英文大小写字母、数字、下划线、连字符，长度 1～128。字段和编号内容保持原样，勿改变大小写、增加空格或在重试时生成新值。

Pay 在远程扣减前生成订单号和稳定编号，一个合并后的订单 SKU 对应一笔扣减。下单请求中重复 skuId 由 Pay 先合并数量。本版仅支持整笔数量一次回补。

成功统一为 HTTP 200，data 是 JSON 布尔值。

```json
{"code":0,"message":"success","data":true}
```

| 请求 | 行为 |
|---|---|
| 首次带编号扣减 | 检查商品 ON、SKU 启用、库存足够。扣库存与写记录一起提交 |
| 同一买家、编号、SKU、数量重复扣减 | 原记录为 DEDUCTED 则返回成功，不再扣，即使商品后来已下架 |
| 同一编号请求内容不一致 | 拒绝，库存不变 |
| 原扣减已回补，再请求同一编号扣减 | 409 / 4204，不开始一笔新扣减 |
| 首次回补 | 匹配原扣减和身份，原子加库存并将记录标为 RESTORED |
| 重复同内容回补 | 返回成功，不重复加库存 |
| 商品已 OFF、DRAFT 或 SKU 禁用后回补 | 仍可回补，商品与规格状态保持原值 |
| 旧格式扣减仅传 quantity | 保留原行为，每次都是一次扣减，无记录，不能按新协议自动回补 |

当前两个接口要求有效登录、BUYER 角色和非空买家 ID。回补与扣减重放还要求 accountId、buyerId 与原记录相同。服务未添加独立的 Pay 服务身份认证。

## 3. 错误返回

| HTTP | code | 含义 |
|---:|---:|---|
| 400 | 400 | 数量为空、非正整数，或编号格式非法、缺少回补编号 |
| 401 | 401 | 未登录或令牌失效 |
| 403 | 403 | 非买家、缺少业务身份，或原记录归属不符 |
| 404 | 4201 | SKU 不存在 |
| 404 | 4203 | 没有找到成功扣减记录 |
| 409 | 4202 | 首次扣减库存不足、商品未上架或 SKU 禁用 |
| 409 | 4204 | 原记录与编号、SKU、数量冲突，或原扣减已回补 |
| 409 | 4205 | 回补后库存将超过 Integer.MAX_VALUE |
| 500 | 500 | 数据库或其他内部错误，结果需核实 |

非 2xx 使用现有统一结构，data 为 null。示例如下。

```json
{"code":4203,"message":"扣减记录不存在","data":null}
```

跨商品并发争用同一个编号由唯一约束兜底，冲突方整笔事务回滚。合法的同一规格重复请求以商品行锁与记录锁协调，只变更一次。

## 4. Pay 侧流程

1. 先确认买家、全部 SKU、商品上架状态以及分价，形成订单快照与金额。
2. 对每个合并后的 SKU 生成 deductRequestId，按序扣减，保留成功和结果未知项。
3. 全部扣成后，在 Pay 的本地事务中保存 orders 和 order_item。
4. 后续 SKU 失败或本地写订单失败时，对已经扣成功的记录调用 restore。
5. 补偿失败记录 orderNo、deductRequestId、skuId、quantity 和异常，继续核实或沿用原编号重试。
6. 对超时结果不能简单当成失败。已确认回补后，再发送原扣减会得到 4204。此时不要换新编号自动扣一次来绕过冲突。
7. 回补先于原扣减完成时可能返回 4203，保留待处理记录并核实，不直接丢弃。
8. 对成功生成的正常订单不要触发落单失败补偿。支付和重复回调都不再次扣库存。
9. 后台补偿如因 Token 过期得到 401，需要明确身份续期或服务身份方案后继续，不能绕过校验。

## 5. Product 持久化与部署

新增表为 stock_deduction，deduct_request_id 为主键，记录 sku_id、quantity、account_id、buyer_id、status、created_at、updated_at。状态为 DEDUCTED / RESTORED。

已有测试数据库先单独执行 [增量建表脚本](sql/V20261224__add_stock_deduction.sql)，再部署本版。该脚本仅新增表，不能为历史扣减补造依据。保留已有 MySQL 数据部署时，完成增量建表后设置 --spring.sql.init.mode=never，避免继承默认 always 后执行含 DROP TABLE 的 schema.sql。H2 新建空库时 schema.sql 会初始化全部表。

商品库存和记录处于同一个本地事务。统一锁顺序为商品行、请求记录、SKU 更新。记录写失败回滚扣减，回补溢出回滚记录状态。H2 内存进程退出后两者一起丢失，重启需协调本轮测试数据。

## 6. 对通示例

准备已上架且启用的规格，初始库存 10，买家 Token 有效。将示例 101 替换为真实 SKU ID。

1. 编号 A 扣 2 件，得到成功，余量 8。
2. 重复 A 扣 2 件，仍为 8。
3. 商品下架或规格禁用。
4. A 回补 2 件，余量 10，商品状态不变。
5. 重复 A 回补，仍为 10。
6. 再用 A 扣库存，得到 409 / 4204。
7. 换另一个买家 Token 回补 A，得到 403。
8. 用不存在的编号回补，得到 404 / 4203。
9. 用新编号测试 Pay 落单失败补偿，检查订单回滚及库存恢复。

已有上架成功接口保持 data=true，查 SKU 与查商品详情契约保持现状。后续订单快照验收继续由双方共同验证。
