# Week 3 支付服务 OpenFeign 接口定义

| 接口 | 提供方 | HTTP 方法与路径 | 状态 |
|---|---|---|---|
| 按账号查买家 | `user-service` | `GET /api/buyers/account/{accountId}` | 待新增 |
| 查询 SKU | `product-service` | `GET /internal/skus/{skuId}` | 复用 |
| 查询商品详情 | `product-service` | `GET /api/products/{id}` | 复用 |
| 单 SKU 扣库存 | `product-service` | `POST /internal/skus/{skuId}/deduct` | 复用 |
| 单 SKU 回补库存 | `product-service` | 路径待确认 | 待新增 |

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

## 4. 单 SKU 扣库存

**POST** `/internal/skus/{skuId}/deduct`

复用 `ProductFacade.deductStock(Long skuId, StockDeductRequest request)`，返回 `ApiResponse<Boolean>`。

| 位置 | 字段 | Java 类型 | 说明 |
|---|---|---|---|
| Path | skuId | Long | 当前购买项的规格 ID |
| Body | quantity | Integer | 正整数，本项购买数量 |
| 响应 | data | Boolean | HTTP 200、code 为 0 且 data 为 true 才确认成功 |

```json
{
  "quantity": 2
}
```

现有接口不接收订单号或幂等键。商品侧对每次 SKU 扣减使用条件更新，防止库存超卖，不承担整单事务。SKU 不存在返回 `404 / 4201`，库存不足、商品下架或不可售可能返回 `409 / 4202`，具体沿用现有商品域实现。

支付侧按购买清单顺序调用，每成功一项记录 skuId 和 quantity。中途失败停止后续扣减，逐项回补已确认成功的项，不生成订单。全部成功后才执行订单本地写事务，落单失败同样逐项回补。库存写请求禁用自动重试。

## 5. 单 SKU 回补库存

此能力尚未公开，具体 HTTP 路径、方法签名和响应由商品服务负责人确认。本节记录支付侧需要的最小契约，不表示接口已实现。

| 数据 | Java 类型 | 约定 |
|---|---|---|
| skuId | Long | 待归还库存的规格 |
| quantity | Integer | 正整数，已确认扣减的数量 |
| 成功结果 | 待确认 | 支付侧必须能明确识别回补成功 |

不通过负数调用扣减接口实现回补。商品下架或 SKU 禁用后仍需允许归还库存，不要求商品侧接收订单号、整单清单或维护订单级幂等记录。

某项回补失败时，支付侧用 `@Slf4j` 的 `log.error` 记录订单号、场景、SKU、数量及异常堆栈，然后继续其他项。不自动重试，不假定接口幂等，不整体重放部分成功的清单。

取消订单在本地取消事务提交后，根据订单明细逐项回补。全部成功才将回补进度置为 SUCCESS，有失败项则保留 PENDING，仍返回取消成功。超时等未确认结果记录明确告警，不承诺自动恢复。
