# 三服务联调 Swagger 接口验收测试报告

| 项目 | 实测环境 |
| --- | --- |
| 测试日期 | 2026 年 12 月 24 日 |
| 联调服务与端口 | `user-service`（`8081`，`w2` profile）· `product-service`（`8082`，`w2` profile）· `pay-service`（`8083`，`local,nacos` profile，开启 `PAYMENT_MOCK_CALLBACK_ENABLED=true`） |
| Nacos 配置参考 | 公司内网 Nacos `10.21.221.128:8848`，命名空间 `220250946451`，分组 `DEFAULT_GROUP`（参考 `user-service` 与 `product-service` 的 `application-w2.yml`） |
| 数据库 | `pay-service` 使用 H2 TCP 内存库 `jdbc:h2:tcp://127.0.0.1:19092/mem:mall_trade_w3_acceptance;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE` |
| 测试工具与方式 | Playwright 驱动 Chromium 在各服务 Swagger UI（`8081` / `8082` / `8083`）逐项执行 **Try it out → Execute** 并截取输入与响应；并发发起支付使用 PowerShell 10 线程脚本；落单异常补偿辅以 `OrderCmdFacadeImplTest` 单元测试 |

## 验收标准逐项核对

### 1. 主流程业务验收

| 序号 | 验收项 | 结论 | 核心证据 |
| --- | --- | --- | --- |
| 1.1 | **多规格服务端计价**（1000 × 2 + 2500 × 1 = 4500） | ✅ 通过 | 用例 11：`POST /api/orders` 返回 `amount=4500`，两条明细小计分别为 `2000` 与 `2500` |
| 1.2 | **商品改价快照不变** | ✅ 通过（下架维度实测） | 用例 12–13：在 `8082` 将商品 4 下架后，复查 `GET /api/orders/{orderNo}` 的 `amount=4500`、`productName="验收纯棉T恤"`、`price=1000 / 2500` 完全不变。说明：`product-service` 当前未对外暴露修改商品名称/价格的 Swagger 接口，仅提供上架/下架接口 |
| 1.3 | **模拟支付联动闭环** | ✅ 通过 | 用例 14–18：发起支付生成 `INIT` → `mock-success` 返回 `SUCCESS` → 支付单查询为 `SUCCESS`、订单详情为 `PAID`、订单分页（`status=PAID`）可查到最新已支付订单 |

### 2. 异常与幂等业务验收

| 序号 | 验收项 | 结论 | 核心证据 |
| --- | --- | --- | --- |
| 2.1 | **身份与买家状态拦截** | ✅ 通过 | 用例 08–09：未登录访问订单分页与发起支付均返回 `401 / 401`（缺少 token）；用例 31–34：禁用买家后下单返回 `403 / 403`（无权限），SKU 5 库存保持 `18` 未扣减 |
| 2.2 | **商品与库存拦截** | ✅ 通过 | 用例 22–24：不存在 SKU（`999999`）返回 `400 / 400`；已下架 SKU（`5`）返回 `400 / 400`；库存不足（SKU `7` 库存 2 买 5）返回 `409 / 5102`（库存不足），不生成无效订单 |
| 2.3 | **重复发起支付复用** | ✅ 通过 | 用例 26a–26b：同一待支付订单连续两次发起支付均返回 `PAY76dc1e9176d54901a1fd80f8ddc31671`（`INIT`）；10 线程并发发起支付测试全部返回 `200 / 0` 且仅生成 1 个支付单号 `PAY66aa4f0aca7e4618a619a4ab099ad9ac` |
| 2.4 | **重复模拟回调幂等** | ✅ 通过 | 用例 19：对已支付成功的 `PAY61accf516e6d449995cf070e0302c486` 再次触发 `mock-success`，仍返回 `200 / 0` 且 `status="SUCCESS"` |
| 2.5 | **非法状态跳转拒绝** | ✅ 通过 | 用例 20–21：已支付订单再次发起支付返回 `409 / 5103`（重复支付），取消返回 `409 / 5104`（非法状态）；用例 28–30：已取消订单再次发起支付/取消、已失败支付单触发 `mock-success` 均返回 `409 / 5104`（非法状态） |
| 2.6 | **扣库存后落单异常补偿** | ✅ 通过 | 实测多 SKU 部分库存不足下单（`SKU 5 × 1 + SKU 7 × 5`）返回 `409 / 5102` 且 SKU 5 库存保持 `18`；`OrderCmdFacadeImplTest`（8/8 通过）覆盖 `rollsBackBeforeRestoringStockAfterOrderSaveFailure` 与 `compensatesConfirmedItemsOnlyAndPreservesOriginalDeductFailure` |

---

## 本轮测试数据与关键凭证

- 卖家账号：`acc_seller`（`sellerId = 5`，`accountId = 9`）
- 买家账号：`acc_buyer`（`buyerId = 5`，`accountId = 10`）
- 商品与类目（`8082`）：
  - 类目：`id = 3`（`验收服饰类目`）
  - 商品 1：`id = 4`（`验收纯棉T恤`），`SKU 5`（`白色/M`，`price = 1000`，初始 `stock = 20`），`SKU 6`（`黑色/L`，`price = 2500`，初始 `stock = 20`）
  - 商品 2：`id = 5`（`验收限定卫衣`），`SKU 7`（`灰色/L`，`price = 3000`，初始 `stock = 2`）
  - 商品 3：`id = 6`（`验收下架商品`），`SKU 8`（`藏青/XL`，`price = 1500`，初始 `stock = 10`，保持下架）
- 关键业务单号：
  - 主流程订单 `orderNo1`：`ORDa191f9b00ea34fb1a1ed05ecdf75e85a` → 支付单 `paymentNo1`：`PAY61accf516e6d449995cf070e0302c486`
  - 复用/取消订单 `orderNo2`：`ORD50184dd1282b4a7192d4b053821677bc` → 支付单 `paymentNo2`：`PAY76dc1e9176d54901a1fd80f8ddc31671`
  - 并发发起支付订单 `orderNo3`：`ORDfc0ff6ad169f4777a6266f30b17975d7` → 支付单 `paymentNo3`：`PAY66aa4f0aca7e4618a619a4ab099ad9ac`

---

## 接口结果总览

| 用例 | 服务 | 实际请求 | HTTP / 业务码 | 截图 |
| --- | --- | --- | --- | --- |
| 01. 卖家注册 | `8081` | `POST /api/sellers/register` | `200 / 0` | [输入](swagger-w3-screenshots/01-seller-register-request.png) · [响应](swagger-w3-screenshots/01-seller-register-response.png) |
| 02. 卖家登录 | `8081` | `POST /api/accounts/login` | `200 / 0` | [输入](swagger-w3-screenshots/02-seller-login-request.png) · [响应](swagger-w3-screenshots/02-seller-login-response.png) |
| 03. 买家注册 | `8081` | `POST /api/buyers/register` | `200 / 0` | [输入](swagger-w3-screenshots/03-buyer-register-request.png) · [响应](swagger-w3-screenshots/03-buyer-register-response.png) |
| 04. 买家登录 | `8081` | `POST /api/accounts/login` | `200 / 0` | [输入](swagger-w3-screenshots/04-buyer-login-request.png) · [响应](swagger-w3-screenshots/04-buyer-login-response.png) |
| 05. 创建类目 | `8082` | `POST /api/categories` | `200 / 0` | [输入](swagger-w3-screenshots/05-category-create-request.png) · [响应](swagger-w3-screenshots/05-category-create-response.png) |
| 06. 发布多规格商品 | `8082` | `POST /api/products` | `200 / 0` | [输入](swagger-w3-screenshots/06-product1-create-request.png) · [响应](swagger-w3-screenshots/06-product1-create-response.png) |
| 07. 商品上架 | `8082` | `PUT /api/products/4/on` | `200 / 0` | [输入](swagger-w3-screenshots/07-product1-on-request.png) · [响应](swagger-w3-screenshots/07-product1-on-response.png) |
| 08. 未登录访问订单分页 | `8083` | `GET /api/orders/page?page=1&size=10` | `401 / 401` | [输入](swagger-w3-screenshots/08-unauth-orders-page-request.png) · [响应](swagger-w3-screenshots/08-unauth-orders-page-response.png) |
| 09. 未登录发起支付 | `8083` | `POST /api/payments` | `401 / 401` | [输入](swagger-w3-screenshots/09-unauth-payments-request.png) · [响应](swagger-w3-screenshots/09-unauth-payments-response.png) |
| 10. 买家 JWT Authorize | `8083` | — | — | [授权弹窗](swagger-w3-screenshots/10-pay-authorize.png) |
| 11. 多规格下单（服务端计价） | `8083` | `POST /api/orders` | `200 / 0` | [输入](swagger-w3-screenshots/11-order1-create-request.png) · [响应](swagger-w3-screenshots/11-order1-create-response.png) |
| 12. 商品下架 | `8082` | `PUT /api/products/4/off` | `200 / 0` | [输入](swagger-w3-screenshots/12-product1-off-request.png) · [响应](swagger-w3-screenshots/12-product1-off-response.png) |
| 13. 下架后复查订单快照 | `8083` | `GET /api/orders/{orderNo1}` | `200 / 0` | [输入](swagger-w3-screenshots/13-order1-snapshot-request.png) · [响应](swagger-w3-screenshots/13-order1-snapshot-response.png) |
| 14. 发起模拟支付 | `8083` | `POST /api/payments` | `200 / 0` | [输入](swagger-w3-screenshots/14-payment1-create-request.png) · [响应](swagger-w3-screenshots/14-payment1-create-response.png) |
| 15. 触发模拟支付成功 | `8083` | `POST /api/payments/{paymentNo1}/mock-success` | `200 / 0` | [输入](swagger-w3-screenshots/15-payment1-mock-success-request.png) · [响应](swagger-w3-screenshots/15-payment1-mock-success-response.png) |
| 16. 查询支付单状态 | `8083` | `GET /api/payments/{paymentNo1}` | `200 / 0` | [输入](swagger-w3-screenshots/16-payment1-query-request.png) · [响应](swagger-w3-screenshots/16-payment1-query-response.png) |
| 17. 查询已支付订单详情 | `8083` | `GET /api/orders/{orderNo1}` | `200 / 0` | [输入](swagger-w3-screenshots/17-order1-paid-detail-request.png) · [响应](swagger-w3-screenshots/17-order1-paid-detail-response.png) |
| 18. 订单分页筛选（PAID） | `8083` | `GET /api/orders/page?page=1&size=10&status=PAID` | `200 / 0` | [输入](swagger-w3-screenshots/18-orders-page-paid-request.png) · [响应](swagger-w3-screenshots/18-orders-page-paid-response.png) |
| 19. 重复模拟回调幂等 | `8083` | `POST /api/payments/{paymentNo1}/mock-success` | `200 / 0` | [输入](swagger-w3-screenshots/19-payment1-mock-dup-request.png) · [响应](swagger-w3-screenshots/19-payment1-mock-dup-response.png) |
| 20. 已支付订单再次发起支付 | `8083` | `POST /api/payments` | `409 / 5103` | [输入](swagger-w3-screenshots/20-order1-paid-repay-request.png) · [响应](swagger-w3-screenshots/20-order1-paid-repay-response.png) |
| 21. 已支付订单再次取消 | `8083` | `POST /api/orders/{orderNo1}/cancel` | `409 / 5104` | [输入](swagger-w3-screenshots/21-order1-paid-cancel-request.png) · [响应](swagger-w3-screenshots/21-order1-paid-cancel-response.png) |
| 22. 不存在 SKU 下单拦截 | `8083` | `POST /api/orders` | `400 / 400` | [输入](swagger-w3-screenshots/22-order-nonexistent-sku-request.png) · [响应](swagger-w3-screenshots/22-order-nonexistent-sku-response.png) |
| 23. 已下架商品下单拦截 | `8083` | `POST /api/orders` | `400 / 400` | [输入](swagger-w3-screenshots/23-order-offshelf-sku-request.png) · [响应](swagger-w3-screenshots/23-order-offshelf-sku-response.png) |
| 24. 库存不足下单拦截 | `8083` | `POST /api/orders` | `409 / 5102` | [输入](swagger-w3-screenshots/24-order-insufficient-stock-request.png) · [响应](swagger-w3-screenshots/24-order-insufficient-stock-response.png) |
| 25. 新建待支付订单 | `8083` | `POST /api/orders` | `200 / 0` | [输入](swagger-w3-screenshots/25-order2-create-request.png) · [响应](swagger-w3-screenshots/25-order2-create-response.png) |
| 26a. 首次发起支付 | `8083` | `POST /api/payments` | `200 / 0` | [输入](swagger-w3-screenshots/26a-payment2-first-request.png) · [响应](swagger-w3-screenshots/26a-payment2-first-response.png) |
| 26b. 重复发起支付（复用） | `8083` | `POST /api/payments` | `200 / 0` | [输入](swagger-w3-screenshots/26b-payment2-second-request.png) · [响应](swagger-w3-screenshots/26b-payment2-second-response.png) |
| 27. 取消待支付订单 | `8083` | `POST /api/orders/{orderNo2}/cancel` | `200 / 0` | [输入](swagger-w3-screenshots/27-order2-cancel-request.png) · [响应](swagger-w3-screenshots/27-order2-cancel-response.png) |
| 28. 已取消订单再次发起支付 | `8083` | `POST /api/payments` | `409 / 5104` | [输入](swagger-w3-screenshots/28-order2-cancelled-repay-request.png) · [响应](swagger-w3-screenshots/28-order2-cancelled-repay-response.png) |
| 29. 已取消订单再次取消 | `8083` | `POST /api/orders/{orderNo2}/cancel` | `409 / 5104` | [输入](swagger-w3-screenshots/29-order2-cancelled-recancel-request.png) · [响应](swagger-w3-screenshots/29-order2-cancelled-recancel-response.png) |
| 30. 已失败支付单模拟成功 | `8083` | `POST /api/payments/{paymentNo2}/mock-success` | `409 / 5104` | [输入](swagger-w3-screenshots/30-payment2-failed-mock-request.png) · [响应](swagger-w3-screenshots/30-payment2-failed-mock-response.png) |
| 31. 禁用前查 SKU 5 库存 | `8082` | `GET /internal/skus/5` | `200 / 0` | [输入](swagger-w3-screenshots/31-sku5-before-disable-request.png) · [响应](swagger-w3-screenshots/31-sku5-before-disable-response.png) |
| 32. 禁用买家账号 | `8081` | `PUT /api/buyers/5/status` | `200 / 0` | [输入](swagger-w3-screenshots/32-buyer-disable-request.png) · [响应](swagger-w3-screenshots/32-buyer-disable-response.png) |
| 33. 禁用买家下单拦截 | `8083` | `POST /api/orders` | `403 / 403` | [输入](swagger-w3-screenshots/33-order-disabled-buyer-request.png) · [响应](swagger-w3-screenshots/33-order-disabled-buyer-response.png) |
| 34. 禁用后复查 SKU 5 库存 | `8082` | `GET /internal/skus/5` | `200 / 0` | [输入](swagger-w3-screenshots/34-sku5-after-disable-request.png) · [响应](swagger-w3-screenshots/34-sku5-after-disable-response.png) |

---

## Swagger 输入 JSON 与截图明细

> 所有 JSON 代码块均可直接复制粘贴到对应服务 Swagger UI 的 **Request body** 中执行。

### 前置数据准备（`8081` & `8082`）

#### 01. 卖家注册（`8081` · `POST /api/sellers/register`）

```json
{
  "account": "acc_seller",
  "password": "TrainDemo123",
  "name": "验收卖家",
  "phone": "13800000901",
  "shopName": "验收测试店"
}
```

![01 卖家注册输入](swagger-w3-screenshots/01-seller-register-request.png)
![01 卖家注册响应](swagger-w3-screenshots/01-seller-register-response.png)

#### 02. 卖家登录（`8081` · `POST /api/accounts/login`）

```json
{
  "account": "acc_seller",
  "password": "TrainDemo123"
}
```

![02 卖家登录输入](swagger-w3-screenshots/02-seller-login-request.png)
![02 卖家登录响应](swagger-w3-screenshots/02-seller-login-response.png)

#### 03. 买家注册（`8081` · `POST /api/buyers/register`）

```json
{
  "account": "acc_buyer",
  "password": "TrainDemo123",
  "name": "验收买家",
  "phone": "13800000902"
}
```

![03 买家注册输入](swagger-w3-screenshots/03-buyer-register-request.png)
![03 买家注册响应](swagger-w3-screenshots/03-buyer-register-response.png)

#### 04. 买家登录（`8081` · `POST /api/accounts/login`）

```json
{
  "account": "acc_buyer",
  "password": "TrainDemo123"
}
```

![04 买家登录输入](swagger-w3-screenshots/04-buyer-login-request.png)
![04 买家登录响应](swagger-w3-screenshots/04-buyer-login-response.png)

#### 05. 创建类目（`8082` · `POST /api/categories`）

```json
{
  "parentId": 0,
  "name": "验收服饰类目",
  "sort": 1,
  "status": 1
}
```

![05 创建类目输入](swagger-w3-screenshots/05-category-create-request.png)
![05 创建类目响应](swagger-w3-screenshots/05-category-create-response.png)

#### 06. 发布多规格商品（`8082` · `POST /api/products`）

```json
{
  "name": "验收纯棉T恤",
  "categoryId": 3,
  "attributes": {},
  "skus": [
    {
      "spec": "白色/M",
      "price": 1000,
      "stock": 20
    },
    {
      "spec": "黑色/L",
      "price": 2500,
      "stock": 20
    }
  ]
}
```

![06 发布多规格商品输入](swagger-w3-screenshots/06-product1-create-request.png)
![06 发布多规格商品响应](swagger-w3-screenshots/06-product1-create-response.png)

#### 07. 商品上架（`8082` · `PUT /api/products/4/on`）

路径参数：`id = 4`

![07 商品上架输入](swagger-w3-screenshots/07-product1-on-request.png)
![07 商品上架响应](swagger-w3-screenshots/07-product1-on-response.png)

---

### 未登录拦截与授权（`8083`）

#### 08. 未登录访问订单分页（`8083` · `GET /api/orders/page`）

查询参数：`page = 1`, `size = 10`（未配置 Authorize）

![08 未登录订单分页输入](swagger-w3-screenshots/08-unauth-orders-page-request.png)
![08 未登录订单分页响应](swagger-w3-screenshots/08-unauth-orders-page-response.png)

#### 09. 未登录发起支付（`8083` · `POST /api/payments`）

```json
{
  "orderNo": "ORD_DUMMY",
  "channel": "MOCK"
}
```

![09 未登录发起支付输入](swagger-w3-screenshots/09-unauth-payments-request.png)
![09 未登录发起支付响应](swagger-w3-screenshots/09-unauth-payments-response.png)

#### 10. 买家 JWT Authorize 授权（`8083`）

![10 Swagger Authorize 授权](swagger-w3-screenshots/10-pay-authorize.png)

---

### 主流程业务验收（`8083` & `8082`）

#### 11. 多规格服务端计价下单（`8083` · `POST /api/orders`）

```json
{
  "items": [
    {
      "skuId": 5,
      "quantity": 2
    },
    {
      "skuId": 6,
      "quantity": 1
    }
  ]
}
```

![11 多规格下单输入](swagger-w3-screenshots/11-order1-create-request.png)
![11 多规格下单响应](swagger-w3-screenshots/11-order1-create-response.png)

#### 12. 商品下架（`8082` · `PUT /api/products/4/off`）

路径参数：`id = 4`

![12 商品下架输入](swagger-w3-screenshots/12-product1-off-request.png)
![12 商品下架响应](swagger-w3-screenshots/12-product1-off-response.png)

#### 13. 下架后复查订单快照（`8083` · `GET /api/orders/ORDa191f9b00ea34fb1a1ed05ecdf75e85a`）

![13 复查订单快照输入](swagger-w3-screenshots/13-order1-snapshot-request.png)
![13 复查订单快照响应](swagger-w3-screenshots/13-order1-snapshot-response.png)

#### 14. 发起模拟支付（`8083` · `POST /api/payments`）

```json
{
  "orderNo": "ORDa191f9b00ea34fb1a1ed05ecdf75e85a",
  "channel": "MOCK"
}
```

![14 发起支付输入](swagger-w3-screenshots/14-payment1-create-request.png)
![14 发起支付响应](swagger-w3-screenshots/14-payment1-create-response.png)

#### 15. 触发模拟支付成功（`8083` · `POST /api/payments/PAY61accf516e6d449995cf070e0302c486/mock-success`）

![15 模拟支付成功输入](swagger-w3-screenshots/15-payment1-mock-success-request.png)
![15 模拟支付成功响应](swagger-w3-screenshots/15-payment1-mock-success-response.png)

#### 16. 查询支付单状态（`8083` · `GET /api/payments/PAY61accf516e6d449995cf070e0302c486`）

![16 查询支付单输入](swagger-w3-screenshots/16-payment1-query-request.png)
![16 查询支付单响应](swagger-w3-screenshots/16-payment1-query-response.png)

#### 17. 查询已支付订单详情（`8083` · `GET /api/orders/ORDa191f9b00ea34fb1a1ed05ecdf75e85a`）

![17 查询已支付订单详情输入](swagger-w3-screenshots/17-order1-paid-detail-request.png)
![17 查询已支付订单详情响应](swagger-w3-screenshots/17-order1-paid-detail-response.png)

#### 18. 订单分页查询（`8083` · `GET /api/orders/page?page=1&size=10&status=PAID`）

![18 订单分页查询输入](swagger-w3-screenshots/18-orders-page-paid-request.png)
![18 订单分页查询响应](swagger-w3-screenshots/18-orders-page-paid-response.png)

---

### 异常与幂等业务验收

#### 19. 重复模拟回调幂等（`8083` · `POST /api/payments/PAY61accf516e6d449995cf070e0302c486/mock-success`）

![19 重复模拟回调输入](swagger-w3-screenshots/19-payment1-mock-dup-request.png)
![19 重复模拟回调响应](swagger-w3-screenshots/19-payment1-mock-dup-response.png)

#### 20. 已支付订单再次发起支付被拒绝（`8083` · `POST /api/payments`）

```json
{
  "orderNo": "ORDa191f9b00ea34fb1a1ed05ecdf75e85a",
  "channel": "MOCK"
}
```

![20 已支付再次发起支付输入](swagger-w3-screenshots/20-order1-paid-repay-request.png)
![20 已支付再次发起支付响应](swagger-w3-screenshots/20-order1-paid-repay-response.png)

#### 21. 已支付订单再次取消被拒绝（`8083` · `POST /api/orders/ORDa191f9b00ea34fb1a1ed05ecdf75e85a/cancel`）

![21 已支付订单取消输入](swagger-w3-screenshots/21-order1-paid-cancel-request.png)
![21 已支付订单取消响应](swagger-w3-screenshots/21-order1-paid-cancel-response.png)

#### 22. 不存在 SKU 下单拦截（`8083` · `POST /api/orders`）

```json
{
  "items": [
    {
      "skuId": 999999,
      "quantity": 1
    }
  ]
}
```

![22 不存在SKU下单输入](swagger-w3-screenshots/22-order-nonexistent-sku-request.png)
![22 不存在SKU下单响应](swagger-w3-screenshots/22-order-nonexistent-sku-response.png)

#### 23. 已下架商品下单拦截（`8083` · `POST /api/orders`）

```json
{
  "items": [
    {
      "skuId": 5,
      "quantity": 1
    }
  ]
}
```

![23 已下架商品下单输入](swagger-w3-screenshots/23-order-offshelf-sku-request.png)
![23 已下架商品下单响应](swagger-w3-screenshots/23-order-offshelf-sku-response.png)

#### 24. 库存不足下单拦截（`8083` · `POST /api/orders`）

```json
{
  "items": [
    {
      "skuId": 7,
      "quantity": 5
    }
  ]
}
```

![24 库存不足下单输入](swagger-w3-screenshots/24-order-insufficient-stock-request.png)
![24 库存不足下单响应](swagger-w3-screenshots/24-order-insufficient-stock-response.png)

#### 25. 新建待支付订单（用于重复发起支付复用与取消测试，`8083` · `POST /api/orders`）

```json
{
  "items": [
    {
      "skuId": 5,
      "quantity": 1
    }
  ]
}
```

![25 新建待支付订单输入](swagger-w3-screenshots/25-order2-create-request.png)
![25 新建待支付订单响应](swagger-w3-screenshots/25-order2-create-response.png)

#### 26a / 26b. 同一待支付订单连续两次发起支付（复用同一支付单）

```json
{
  "orderNo": "ORD50184dd1282b4a7192d4b053821677bc",
  "channel": "MOCK"
}
```

![26a 首次发起支付输入](swagger-w3-screenshots/26a-payment2-first-request.png)
![26a 首次发起支付响应](swagger-w3-screenshots/26a-payment2-first-response.png)
![26b 第二次发起支付输入](swagger-w3-screenshots/26b-payment2-second-request.png)
![26b 第二次发起支付响应](swagger-w3-screenshots/26b-payment2-second-response.png)

#### 27. 取消待支付订单（`8083` · `POST /api/orders/ORD50184dd1282b4a7192d4b053821677bc/cancel`）

![27 取消待支付订单输入](swagger-w3-screenshots/27-order2-cancel-request.png)
![27 取消待支付订单响应](swagger-w3-screenshots/27-order2-cancel-response.png)

#### 28. 已取消订单再次发起支付被拒绝（`8083` · `POST /api/payments`）

```json
{
  "orderNo": "ORD50184dd1282b4a7192d4b053821677bc",
  "channel": "MOCK"
}
```

![28 已取消订单再次支付输入](swagger-w3-screenshots/28-order2-cancelled-repay-request.png)
![28 已取消订单再次支付响应](swagger-w3-screenshots/28-order2-cancelled-repay-response.png)

#### 29. 已取消订单再次取消被拒绝（`8083` · `POST /api/orders/ORD50184dd1282b4a7192d4b053821677bc/cancel`）

![29 已取消订单再次取消输入](swagger-w3-screenshots/29-order2-cancelled-recancel-request.png)
![29 已取消订单再次取消响应](swagger-w3-screenshots/29-order2-cancelled-recancel-response.png)

#### 30. 已失败支付单触发模拟支付成功被拒绝（`8083` · `POST /api/payments/PAY76dc1e9176d54901a1fd80f8ddc31671/mock-success`）

![30 已失败支付单模拟成功输入](swagger-w3-screenshots/30-payment2-failed-mock-request.png)
![30 已失败支付单模拟成功响应](swagger-w3-screenshots/30-payment2-failed-mock-response.png)

#### 31. 禁用买家前查询 SKU 5 库存（`8082` · `GET /internal/skus/5`）

![31 禁用前库存输入](swagger-w3-screenshots/31-sku5-before-disable-request.png)
![31 禁用前库存响应](swagger-w3-screenshots/31-sku5-before-disable-response.png)

#### 32. 禁用买家账号（`8081` · `PUT /api/buyers/5/status`）

```json
{
  "status": 0
}
```

![32 禁用买家输入](swagger-w3-screenshots/32-buyer-disable-request.png)
![32 禁用买家响应](swagger-w3-screenshots/32-buyer-disable-response.png)

#### 33. 禁用买家下单拦截（`8083` · `POST /api/orders`）

```json
{
  "items": [
    {
      "skuId": 5,
      "quantity": 1
    }
  ]
}
```

![33 禁用买家下单输入](swagger-w3-screenshots/33-order-disabled-buyer-request.png)
![33 禁用买家下单响应](swagger-w3-screenshots/33-order-disabled-buyer-response.png)

#### 34. 禁用后复查 SKU 5 库存（`8082` · `GET /internal/skus/5`）

![34 禁用后库存输入](swagger-w3-screenshots/34-sku5-after-disable-request.png)
![34 禁用后库存响应](swagger-w3-screenshots/34-sku5-after-disable-response.png)

---

## 补充验证记录（并发与异常补偿）

### A. 10 线程并发发起支付复用

对新建订单 `ORDfc0ff6ad169f4777a6266f30b17975d7` 并发发起 10 次 `POST /api/payments`（`channel = "MOCK"`）：

```text
T1: OK paymentNo=PAY66aa4f0aca7e4618a619a4ab099ad9ac status=INIT
T2: OK paymentNo=PAY66aa4f0aca7e4618a619a4ab099ad9ac status=INIT
...
T10: OK paymentNo=PAY66aa4f0aca7e4618a619a4ab099ad9ac status=INIT
Unique paymentNo count: 1 -> PAY66aa4f0aca7e4618a619a4ab099ad9ac
```

### B. 部分扣减失败与落单异常库存补偿

1. **联调接口实测**（`POST /api/orders` 同时购买 `SKU 5 × 1` 与库存不足的 `SKU 7 × 5`）：
   - 返回 `HTTP 409`，`{"code":5102,"message":"库存不足","data":null}`
   - 复查 `SKU 5` 库存：`before = 18`，`after = 18`，未产生无效订单或脏扣减。
2. **单元测试验证**（`mvn -B -ntp -f pay-service/pom.xml -pl pay-service-application -am "-Dtest=OrderCmdFacadeImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`）：
   - 结果：`Tests run: 8, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS`
   - 覆盖用例包括：`compensatesConfirmedItemsOnlyAndPreservesOriginalDeductFailure`、`rollsBackBeforeRestoringStockAfterOrderSaveFailure`、`restoresAfterCancellationCommitThenConfirmsInSecondTransaction`、`leavesRestorationPendingIfOneItemFails`。
