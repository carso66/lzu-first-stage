# Week 3 支付服务 OpenFeign 接口定义

| 接口 | 提供方 | HTTP 方法与路径 | 状态 |
|---|---|---|---|
| 按账号查买家 | `user-service` | `GET /api/buyers/account/{accountId}` | 待新增 |
| 查询 SKU | `product-service` | `GET /internal/skus/{skuId}` | 复用 |
| 查询商品详情 | `product-service` | `GET /api/products/{id}` | 复用 |
| 整单扣库存 | `product-service` | `POST /internal/stocks/deduct` | 待新增 |
| 整单回补库存 | `product-service` | `POST /internal/stocks/{orderNo}/restore` | 待新增 |

## 公共约定

| 位置 | 字段 | Java 类型 | 约定 |
|---|---|---|---|
| Header | `Authorization` | `String` | 必填，透传当前请求的 `Bearer <token>` |
| Header | `Content-Type` | `String` | 有请求体时填 `application/json` |
| 响应 | `code` | `int` | HTTP 200 且业务码为 `0` 表示成功 |
| 响应 | `message` | `String` | 成功为 `success`，失败为错误提示 |
| 响应 | `data` | `T` | 成功时类型见各接口，失败时为 `null` |

各接口均无 Query 参数。下表中的错误写作 `HTTP 状态码 / 业务码`。通用错误为 `400 / 400` 参数错误、`401 / 401` 凭证无效、`403 / 403` 无权限、`500 / 500` 系统异常。

## 1. 按账号查买家

**GET** `/api/buyers/account/{accountId}` · 无请求体

`BuyerFacade.detailByAccountId(Long accountId)` → `ApiResponse<BuyerAccountResponse>`

| 位置 | 字段 | Java 类型 | 说明 |
|---|---|---|---|
| Path | `accountId` | `Long` | 必填，当前登录买家的账号 ID |
| 响应 | `data.buyerId` | `Long` | 买家主键，例如 `23` |
| 响应 | `data.accountId` | `Long` | 关联账号 ID，例如 `100`，须与路径参数一致 |
| 响应 | `data.name` | `String` | 买家名称，可为空 |
| 响应 | `data.status` | `Integer` | 买家状态，`1` 启用、`0` 禁用 |
| 响应 | `data.accountStatus` | `Integer` | 账号状态，`1` 启用、`0` 禁用 |

`403 / 403` 角色非 `BUYER` 或查询他人账号。 `404 / 2001` 未找到关联买家。查询成功时返回实际状态，两个状态均为 `1` 才允许下单。

## 2. 查询 SKU

**GET** `/internal/skus/{skuId}` · 无请求体

`ProductFacade.getSku(Long skuId)` → `ApiResponse<SkuResponse>`

| 位置 | 字段 | Java 类型 | 说明 |
|---|---|---|---|
| Path | `skuId` | `Long` | 必填，购买项的 SKU ID |
| 响应 | `data.id` | `Long` | SKU ID |
| 响应 | `data.productId` | `Long` | 所属商品 ID，用于查询商品详情 |
| 响应 | `data.spec` | `String` | 规格描述，例如“白色/M” |
| 响应 | `data.price` | `Long` | 成交单价，单位为分，须大于 0 |
| 响应 | `data.stock` | `Integer` | 可用库存，单位为件 |
| 响应 | `data.status` | `Integer` | SKU 状态，`1` 启用、`0` 禁用 |

`404 / 4201` SKU 不存在。

## 3. 查询商品详情

**GET** `/api/products/{id}` · 无请求体

`ProductFacade.detail(Long id)` → `ApiResponse<ProductResponse>`

| 位置 | 字段 | Java 类型 | 说明 |
|---|---|---|---|
| Path | `id` | `Long` | 必填，取 SKU 响应的 `data.productId` |
| 响应 | `data.id` | `Long` | 商品 ID |
| 响应 | `data.name` | `String` | 商品名称，写入订单快照 |
| 响应 | `data.categoryId` | `Long` | 类目 ID |
| 响应 | `data.status` | `String` | `DRAFT` 草稿、`ON` 上架、`OFF` 下架，只有 `ON` 可售 |
| 响应 | `data.attributes` | `Map<String, String>` | 商品属性，键为属性名，值为属性值 |
| 响应 | `data.skus` | `List<SkuDTO>` | 商品规格列表 |
| 响应 | `data.skus[].id` | `Long` | SKU ID |
| 响应 | `data.skus[].productId` | `Long` | 所属商品 ID |
| 响应 | `data.skus[].spec` | `String` | 规格描述 |
| 响应 | `data.skus[].price` | `Long` | 规格单价，单位为分 |
| 响应 | `data.skus[].stock` | `Integer` | 可用库存，单位为件 |
| 响应 | `data.skus[].status` | `Integer` | SKU 状态，`1` 启用、`0` 禁用 |

`404 / 4101` 商品不存在。

## 4. 整单扣库存

**POST** `/internal/stocks/deduct`

`ProductFacade.deductStockBatch(StockBatchDeductRequest request)` → `ApiResponse<Boolean>`

| 位置 | 字段 | Java 类型 | 说明 |
|---|---|---|---|
| Body | `orderNo` | `String` | 必填，1–64 字符，每笔新订单生成新单号 |
| Body | `items` | `List<StockBatchDeductItem>` | 必填，完整购买清单，至少一项 |
| Body | `items[].skuId` | `Long` | 必填，SKU ID，正整数 |
| Body | `items[].quantity` | `Integer` | 必填，购买件数，至少为 1 |
| 响应 | `data` | `Boolean` | `true` 表示整单已扣减 |

```json
{
  "orderNo": "ORDa86c31f2169241e3a841f479ad5f8632",
  "items": [
    {"skuId": 101, "quantity": 2},
    {"skuId": 102, "quantity": 1}
  ]
}
```

**扣减前先按 `orderNo` 查库存记录。** 已有记录时，先比较 Token 中的 `accountId` 与首次扣减账号，账号不同返回 `403 / 403`。同一账号按下表处理。

| 库存记录 | 判断条件 | 返回结果 |
|---|---|---|
| 无记录 | 首次扣减 | 校验商品、SKU 和库存，整批扣减成功后返回 `200 / 0`、`data=true` |
| 已扣减 | SKU 和各自总件数相同，忽略排列顺序 | 返回 `200 / 0`、`data=true`，库存只扣一次 |
| 已扣减 | SKU 或总件数不同 | 返回 `409 / 409`，订单号与原扣减清单冲突 |
| 已回补 | 再次请求扣减 | 返回 `409 / 409`，库存无变化 |

`orderNo` 是唯一幂等键。首次扣减、保存账号和实际扣减明细在同一事务提交，任一项失败整批回滚。并发同单由订单号唯一约束防重，冲突后重读记录并按上表返回。

| HTTP | 业务码 | 首次扣减失败原因 |
|---|---|---|
| 400 | 400 | 参数非法、商品未上架或 SKU 已禁用 |
| 404 | 4101 | 商品不存在 |
| 404 | 4201 | SKU 不存在 |
| 409 | 4202 | 库存不足，支付侧映射为 `409 / 5102` |

## 5. 整单回补库存

**POST** `/internal/stocks/{orderNo}/restore` · 无请求体

`ProductFacade.restoreStock(String orderNo)` → `ApiResponse<Boolean>`

| 位置 | 字段 | Java 类型 | 说明 |
|---|---|---|---|
| Path | `orderNo` | `String` | 必填，1–64 字符，原扣减订单号 |
| 响应 | `data` | `Boolean` | `true` 表示整单已回补 |

| 库存记录 | HTTP | 业务码 | 处理 |
|---|---|---|---|
| 无记录 | 404 | 404 | 找不到原扣减记录 |
| 账号不一致 | 403 | 403 | 拒绝回补 |
| 已扣减 | 200 | 0 | 按原扣减明细全量退还，标记已回补，返回 `data=true` |
| 已回补 | 200 | 0 | 直接返回 `data=true`，库存只加回一次 |
| 回补失败 | 500 | 500 | 整批回滚 |

商品下架或 SKU 禁用后仍可回补。回补状态与库存变更在同一事务提交。扣减和回补均关闭自动重试。
