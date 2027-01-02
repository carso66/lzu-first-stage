# 【技术方案】第一阶段训练 支付服务（下单 + 支付）V1.3

> 配套决策工作台：[AIGENTS1.md](./AIGENTS1.md)。本文所有结论均来自已拍板决策（`AIGENTS1.md` §3 与 `三服务联调/三服务联调AGENTS.md` §6），需求依据可追溯；上游契约中 product-service 侧能力（`productName` 字段、`restore` 接口、`/internal/**` 鉴权）已实现并经审查验证通过（product 自身 TECH/PRD 文档待补，不影响 pay 落地）。

## 文档变更日志

| 日期 | 版本 | 改动人 | 内容 |
|---|---|---|---|
| 2026-12-23 | 1.0.0 | 学员 | S2 技术方案初版：领域模型、双状态机、表结构、下单/支付时序、四大核心技术、11 步作业边界 |
| 2026-12-24 | 1.1.0 | 学员 | 回写 17 条已拍板决策（Q1–Q11 + N1–N6）：单号生成、快照拼接、扣库存抛异常语义、回补接口、错误码 HTTP 翻译、买家身份/越权、幂等键；清除全部 `【待决策·Qx】` 标记 |
| 2026-12-25 | 1.2.0 | 学员 | 依据 product-service 代码审查结论，将上游 product 侧能力标注由「待实现/待回写 product TECH」更新为「已实现并验证通过」（restore 含幂等、productName、/internal/** 鉴权、卖家写操作验 SELLER）；§8.1 明确 pay 取 productName+spec 拼接快照 |
| 2026-12-27 | 1.3.0 | 学员 | 统一调用链口径（Ability 归 CmdFacade、DomainFacade=单聚合）；补 DomainFacade 方法集、Repository 条件更新签名、MybatisPlusConfig、ProductAbility deductRequestId/restoreStock、SkuInfo.spec；修正 §6 时序图与 §8.3/§8.4/§14 与此一致 |

---

## 1. 术语

| 术语 | 说明 |
|---|---|
| 订单 Order | 买家一次购买行为的交易主记录（orderNo、buyerId、status、amount、createdAt） |
| 订单明细 OrderItem | 订单下的单个购买条目，记录 skuId、productName（快照）、成交单价 price、数量 quantity、小计 amount |
| 支付单 Payment | 针对一笔待支付订单发起的模拟支付请求记录（paymentNo、orderNo、amount、status、idempotentKey） |
| 商品快照 | 下单瞬间固化保存的商品名与成交单价，后续商家改价/下架绝不影响历史订单 |
| 幂等 | 同一业务请求被连续/重复触发时，最终业务状态保持一致，不重复建单、不重复扣款 |
| 跨服务补偿 | 库存扣减成功后若落单失败，交易侧主动回补库存或输出告警，避免账实不一致 |

---

## 2. 需求与范围

- **下单**：多 SKU（服务端计价 + 商品快照）、校验买家启用与 SKU 上架/库存、调用商品服务扣库存、生成待支付订单。
- **订单**：详情（含明细快照）、当前买家分页（支持 `status` 筛选）、取消（选修，回补库存）。
- **支付**：发起支付（复用 `INIT` 单 + 唯一索引防重）、支付单查询、`mock-success`（幂等回调 + 订单转 `PAID`）。
- **幂等**：重复发起支付复用同一 `paymentNo`；重复 `mock-success` 幂等返回成功。
- **不做**：真实第三方支付渠道、退款、分账结算、履约物流、优惠券、Seata 分布式事务、RocketMQ、Redis 分布式锁、风控/多币种/对账。

---

## 3. 用例

| 角色 | 用例 |
|---|---|
| 买家 | 下单、查看订单详情/列表、发起支付、查看支付单、触发 mock 支付成功、取消未支付订单（选修） |
| 上游（user-service） | 供交易侧校验买家存在且启用（`BuyerFacade.detail`） |
| 上游（product-service） | 供交易侧查 SKU（`getSku`）、扣库存（`deductStock`）、回补库存（`restore`） |

### 3.1 下单业务流程图

```mermaid
flowchart TD
    A["买家提交下单<br/>items(skuId, quantity)"] --> B{"登录且 token 有效?"}
    B -->|"否"| C["401 拒绝<br/>无写入"]
    B -->|"是"| D{"role==BUYER 且买家存在且启用?"}
    D -->|"否"| E["403 拒绝<br/>不扣库存"]
    D -->|"是"| F{"每个 SKU 存在且上架?"}
    F -->|"否"| G["400/404 拒绝<br/>不扣库存"]
    F -->|"是"| H{"库存充足(sku.stock >= qty)?"}
    H -->|"否"| I["409 STOCK_NOT_ENOUGH(5102)<br/>不落单"]
    H -->|"是"| J["逐 SKU 扣库存<br/>(product-service 条件更新)"]
    J --> K{"扣库存全部成功?"}
    K -->|"否"| L["回补已扣 SKU(restore)<br/>拒绝下单"]
    K -->|"是"| M["服务端计价 + 快照<br/>落库 orders + order_item"]
    M --> N{"落单成功?"}
    N -->|"否"| O["回补库存 restore(失败则 ERROR 告警)<br/>500 拒绝"]
    N -->|"是"| P["返回订单(CREATED)"]
```

### 3.2 支付业务流程图

```mermaid
flowchart TD
    A["买家提交发起支付<br/>orderNo, channel"] --> B{"登录且 token 有效?"}
    B -->|"否"| C["401 拒绝"]
    B -->|"是"| D{"订单存在且 CREATED?"}
    D -->|"否"| E["404/409 拒绝"]
    D -->|"是"| F{"已有支付单?"}
    F -->|"INIT 单已存在"| G["复用并返回同一 paymentNo"]
    F -->|"SUCCESS 已存在"| H["409 DUPLICATE_PAY(5103)"]
    F -->|"无"| I["创建 INIT 支付单<br/>(uk_payment_order 兜底)"]
    I --> J["返回支付单(INIT)"]
```

---

## 4. 领域模型

### 4.1 聚合划分

| 聚合根 | 内部对象 | 职责 |
|---|---|---|
| Order | OrderItem（实体，1:N） | 订单主记录、明细快照、状态流转 |
| Payment | —（基础字段） | 支付单、幂等键、状态流转 |

- `BuyerInfo`、`SkuInfo` 为值对象（跨域只读信息），不入库。
- `Order` / `OrderItem` / `Payment` 均继承 `BaseEntity`（id、createdAt、updatedAt、version）。

### 4.2 关键不变性

- **明细数量**：一次下单至少 1 个明细（`items` 非空，`quantity >= 1`）。
- **服务端计价**：`order.amount = Σ item.amount = Σ(price × quantity)`，金额统一 `Long` 分，绝不信任外部传入的任何价格/总额。
- **快照防篡改**：`order_item.productName`（=「商品名 + 规格」单字段拼接）与 `order_item.price` 固化于下单瞬间；后续商品改价/改名/下架不影响历史订单。
- **单号生成**：订单号/支付单号 = `时间戳(ms) + 随机数`，唯一索引（`uk_orders_no` / `uk_payment_no`）兜底。
- **一对一**：一笔订单最多一条支付单（复用逻辑 + `uk_payment_order` 唯一索引兜底）；幂等键 `idempotent_key = orderNo`。
- **金额一致**：`payment.amount = order.amount`，不允许外部篡改；`mock-success` 不接收任何金额入参。
- **买家身份**：`buyerId = token userId`（`role=BUYER` 时即买家表 id），下单/查询入口必须校验 `role==BUYER`；订单详情/取消必须校验订单归属为当前买家。
- **不超卖**：库存绝不扣成负数（交易侧前置校验 `stock >= qty` + 商品侧条件更新兜底，双保险）。
- **先扣后落**：先扣库存再落单；落单失败必须回补库存或告警，绝不残留「扣了库存无订单」。

### 4.3 状态与双状态机

```mermaid
stateDiagram-v2
    state "订单状态机 (OrderStatus)" as OrderSM {
        [*] --> CREATED: 下单成功
        CREATED --> PAID: mock-success 回调成功
        CREATED --> CANCELLED: 取消订单(选修)
        PAID --> [*]
        CANCELLED --> [*]
    }
```

```mermaid
stateDiagram-v2
    state "支付状态机 (PaymentStatus)" as PaySM {
        [*] --> INIT: 发起支付
        INIT --> SUCCESS: mock-success 回调成功
        INIT --> FAILED: 支付失败（仅预留，本期不触达）
        SUCCESS --> [*]
        FAILED --> [*]
    }
```

- 订单仅允许 `CREATED → PAID`、`CREATED → CANCELLED`；`PAID` / `CANCELLED` 为终态，禁止反向或二次流转。
- 支付仅允许 `INIT → SUCCESS`、`INIT → FAILED`；`FAILED` 禁止逆转为 `SUCCESS`。
- 非法流转一律由静态 `OrderDomainService` / `PaymentDomainService` 抛 `BizException(PayServiceErrorCode.INVALID_STATUS=5104)`，映射 HTTP 409。
- `PaymentStatus.FAILED` 本期仅预留枚举、不实际触达（接口全集无 mock-fail）；`mock-success` 遇 `FAILED` 抛 `INVALID_STATUS(5104)`→409。

---

## 5. 表结构（与骨架 `schema.sql` 一致，不增删）

### orders

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键，自增 |
| order_no | varchar(64) | 订单号，唯一 |
| buyer_id | bigint | 买家 id |
| status | varchar(16) | CREATED / PAID / CANCELLED，默认 CREATED |
| amount | bigint | 订单总额（分，Long） |
| created_at / updated_at | bigint | 时间（毫秒） |
| version | int | 版本号 |

索引：`uk_orders_no(order_no)`、`idx_orders_buyer_status(buyer_id, status)`。

### order_item

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键，自增 |
| order_no | varchar(64) | 所属订单号 |
| sku_id | bigint | SKU id |
| product_name | varchar(128) | 商品名快照（=「商品名 + 规格」拼接） |
| price | bigint | 成交单价（分，Long）快照 |
| quantity | int | 购买数量 |
| amount | bigint | 小计（分，Long）= price × quantity |
| created_at / updated_at | bigint | 时间（毫秒） |
| version | int | 版本号 |

索引：`idx_order_item_order(order_no)`。

### payment

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键，自增 |
| payment_no | varchar(64) | 支付单号，唯一 |
| order_no | varchar(64) | 所属订单号，唯一 |
| amount | bigint | 支付金额（分，Long）= 订单总额 |
| status | varchar(16) | INIT / SUCCESS / FAILED，默认 INIT |
| idempotent_key | varchar(128) | 幂等键 = orderNo（与 `uk_payment_order` 一致） |
| created_at / updated_at | bigint | 时间（毫秒） |
| version | int | 版本号 |

索引：`uk_payment_no(payment_no)`、`uk_payment_order(order_no)`。

---

## 6. 时序

### 6.1 下单（含跨服务补偿边界）

```mermaid
sequenceDiagram
    autonumber
    actor B as 买家调用方
    participant C as OrderController
    participant F as OrderFacadeImpl
    participant CF as OrderCmdFacadeImpl
    participant U as UserAbility/UserProxy
    participant P as ProductAbility/ProductProxy
    participant DF as OrderDomainFacade
    participant R as OrderRepository

    B->>C: POST /api/orders (Bearer Token + items)
    C->>F: create(request)
    F->>CF: create(request)
    Note over CF: buyerId = UserContext.get().getUserId()；入口校验 role==BUYER，否则 403
    Note over CF,P: Feign RequestInterceptor 透传 Authorization Header
    CF->>U: getBuyer(buyerId)
    alt 买家不存在(404) 或 status != 1(403)
        U-->>CF: 抛 FeignException（下游 404/403）
        CF-->>B: 按 HTTP 翻译 404/403（未扣库存，无脏数据）
    else 买家启用
        loop 每个 item（deductRequestId = orderNo-skuId，逐 SKU 唯一）
            CF->>P: getSku(skuId)（校验在架 + 服务端计价 + 组装快照 productName+spec）
            CF->>P: deductStock(skuId, qty, deductRequestId)（条件更新；失败按 HTTP 翻译）
        end
        alt 任一扣减失败
            Note over CF: 回补已成功扣减的 SKU（restoreStock(skuId, qty, deductRequestId)）
            CF-->>B: 409 STOCK_NOT_ENOUGH(5102)
        else 扣库存成功（mall_product 已 COMMIT）
            Note over CF: 本地 @Transactional 落 orders + order_item
            CF->>DF: createOrder(order)
            DF->>R: save(order)（级联保存 items）
            alt 落单成功
                R-->>B: 200 OrderResponse(CREATED)
            else 落单抛异常
                Note over CF,R: 本地事务回滚，但商品库库存已扣减
                CF->>P: restoreStock(skuId, qty, deductRequestId) 回补（失败则 ERROR 告警）
                CF-->>B: 500 下单失败
            end
        end
    end
```

### 6.2 发起支付（幂等复用）

```mermaid
sequenceDiagram
    autonumber
    actor B as 买家调用方
    participant C as PaymentController
    participant F as PaymentFacadeImpl
    participant CF as PaymentCmdFacadeImpl
    participant ODF as OrderDomainFacade
    participant DF as PaymentDomainFacade
    participant R as PaymentRepository

    B->>C: POST /api/payments (orderNo, channel)
    C->>F: create(request)
    F->>CF: create(request)
    CF->>ODF: getOrder(orderNo)（校验订单存在且 CREATED，否则 404/409）
    CF->>DF: createPayment(orderNo, order.amount)
    DF->>R: findByOrderNo(orderNo)
    alt 已存在 INIT 单
        DF-->>B: 200 复用同一 paymentNo
    else 已存在 SUCCESS 单
        DF-->>B: 409 DUPLICATE_PAY(5103)
    else 无支付单
        DF->>R: save(payment)（uk_payment_order 兜底，DuplicateKey 转 409）
        DF-->>B: 200 PaymentResponse(INIT)
    end
```

### 6.3 mock-success（幂等回调 + 联动流转）

```mermaid
sequenceDiagram
    autonumber
    actor C as 调用方(模拟渠道回调)
    participant F as PaymentFacadeImpl
    participant CF as PaymentCmdFacadeImpl
    participant DF as PaymentDomainFacade
    participant ODF as OrderDomainFacade
    participant R as PaymentRepository

    C->>F: POST /api/payments/{paymentNo}/mock-success
    F->>CF: mockSuccess(paymentNo)
    CF->>DF: getPayment(paymentNo)
    alt 支付单不存在
        DF-->>C: 404 PAYMENT_NOT_FOUND(5101)
    else 已 SUCCESS
        DF-->>C: 200 幂等返回 SUCCESS
    else 已 FAILED
        DF-->>C: 409 INVALID_STATUS(5104)
    else INIT
        CF->>ODF: getOrder(payment.orderNo)（校验订单存在且 CREATED）
        CF->>ODF: markPaid(orderNo)（条件更新 CREATED→PAID）
        CF->>DF: markSuccess(paymentNo)（条件更新 INIT→SUCCESS）
        CF-->>C: 200 SUCCESS（订单已 PAID）
    end
```

---

## 7. 接口设计（均需 Bearer Token）

| 方法 | 路径 | 说明 | 状态 |
|---|---|---|---|
| POST | /api/orders | 下单（服务端计价 + 快照 + 扣库存） | 骨架占位 → W3 必补 |
| GET | /api/orders/{orderNo} | 订单详情（含明细快照） | 骨架占位 → W3 必补 |
| GET | /api/orders/page | 当前买家订单分页（支持 status） | 骨架占位 → W3 必补 |
| POST | /api/payments | 发起支付（复用 INIT 单 + 唯一索引防重） | 骨架占位 → W3 必补 |
| GET | /api/payments/{paymentNo} | 支付单查询 | 骨架占位 → W3 必补 |
| POST | /api/payments/{paymentNo}/mock-success | mock 支付成功（幂等回调 + 订单转 PAID） | 骨架占位 → W3 必补 |
| POST | /api/orders/{orderNo}/cancel | 取消未支付订单 + 回补库存（回补依赖 product `restore`） | 骨架占位 → 选修（是否实现待定） |

> 对外契约（`OrderFacade` 4 接口、`PaymentFacade` 3 接口）与 `Request`/`Response` 字段签名**保持不变**：`CreateOrderRequest.items[].skuId/quantity`（无金额字段）、`OrderResponse(orderNo, buyerId, status, amount, items, createdAt)`、`PaymentResponse(paymentNo, orderNo, amount, status)`。

---

## 8. 关键方案

### 8.1 服务端计价与商品快照防篡改

- `CreateOrderRequest` 只接收 `skuId` 与 `quantity >= 1`（明细至少 1 项），**不接收任何金额字段**。
- `OrderCmdFacadeImpl` 经 `ProductAbility.getSku(skuId)` 获取在架 `SkuInfo`（校验存在且上架，否则 400/404），按 `itemAmount = sku.price × quantity`（Long 分）累加 `totalAmount`，把 `productName`（快照）与成交单价 `sku.price` 写入 `OrderItem`。
- **快照 `productName` = 「商品名 + 规格」单字段拼接**：pay 经 `ProductAbility.getSku` 取 `SkuInfo`（含 `productName` 与 `spec` 两个字段，`spec` 为 SkuInfo 值对象字段，pay 表结构不变），由 `OrderCmdFacadeImpl` 拼接 `productName + spec` 写入 `OrderItem.productName`。注意：**快照拼接是 CmdFacade 的 enrich 动作（非 DomainService 纯函数）**。
- 订单详情只读快照，不回查商品最新价。

### 8.2 支付幂等三层防线

| 层级 | 解决的问题 | 落地做法 |
|---|---|---|
| 1. 复用未支付单 | 连续点击发起支付 | 先按 `orderNo` 查支付单：已有 `INIT` 直接返回同一 `paymentNo`；已 `SUCCESS` 抛 `DUPLICATE_PAY(5103)` |
| 2. 唯一索引兜底 | 高并发同时跳过「查无记录」 | `payment.order_no` 唯一索引 `uk_payment_order`；冲突抛 `DuplicateKeyException` 转 409 |
| 3. 条件状态流转 | mock-success 重复/并发回调 | 已 `SUCCESS` 直接幂等返回；`INIT → SUCCESS` 用条件更新（影响行数 == 1）后再将订单 `CREATED → PAID` |

- 幂等键 `payment.idempotent_key = orderNo`（与 `uk_payment_order` 一致，一笔订单一条支付单）。
- `mock-success` 不接收任何金额入参，支付金额恒 = 订单总额（PRD「金额取自订单总额，不允许外部篡改」）。

### 8.3 跨服务「部分失败」补偿

- **为什么本地 `@Transactional` 回滚不了远程扣库存**：`@Transactional` 只绑定本地数据源 `mall_trade`；`ProductProxy.deductStock` 经 HTTP 返回成功时，`product-service` 的 `mall_product` 事务已 COMMIT，本地回滚对远端无效。
- **扣库存为抛异常语义**：product `deductStock` 条件更新影响行数为 0 时抛 `4202 STOCK_NOT_ENOUGH`、SKU 不存在抛 `4201 SKU_NOT_FOUND`；pay 侧按下游 HTTP 状态码翻译（404→`NOT_FOUND`、409→`STOCK_NOT_ENOUGH(5102)`），见 §8.4 / §9。
- **处理方案（先扣后落 + 逐 SKU 回补）**：先扣库存再落单；`try { orderDomainFacade.createOrder(order); } catch (Exception e)` 捕获落单异常，立即调用 `ProductProxy.restore(skuId, qty)` 回补库存（补偿也失败则打 `ERROR` 告警日志并向上抛异常，绝不静默吞掉）。多 SKU 逐 SKU 扣减，任一扣减失败即回补「已成功扣减」的 SKU。`deductRequestId = orderNo-skuId`（逐 SKU 唯一），不得全单复用 orderNo，否则命中 product `uk_deduct_request_id` 唯一索引。
- **回补接口**：product 新增内部接口 `POST /internal/skus/{skuId}/restore`（条件更新 `stock = stock + qty`，兼卖家手动补库存），请求体加可选 `deductRequestId` 做轻量幂等（product 侧扣减记录表 `status: DEDUCTED→RESTORED`，防补偿重试多加库存）；这是 pay 补偿的落点，product 侧已实现并经审查验证通过（product 自身 TECH/PRD 文档待补）。

### 8.4 跨服务调用与 Feign Token 透传

- 调用链（唯一口径）：`OrderCmdFacadeImpl → {UserAbility/ProductAbility（跨服务，只在 CmdFacade 调）+ OrderDomainFacade（单聚合）} → infrastructure-port(UserProxy/ProductProxy) → OpenFeign(带 RequestInterceptor 透传 Authorization) → user-service(GET /api/buyers/{buyerId}) / product-service(GET /internal/skus/{skuId}、POST /internal/skus/{skuId}/deduct、POST /internal/skus/{skuId}/restore)`；`OrderDomainFacade → {OrderDomainService（静态纯函数）+ OrderRepository}`。**DomainFacade 不直接调 Ability**（DomainFacade=单聚合原子能力组合；跨聚合/跨服务协作上收 CmdFacadeImpl 编排）。
- `infrastructure-port` 定义 `FeignAuthInterceptor implements RequestInterceptor`，从 `RequestContextHolder` 读当前 `Authorization`，非空写入下游请求头；不透传会导致上游 401。
- **买家身份与越权**：`buyerId = token userId`（`role=BUYER` 时 `userId` 即买家表 id），下单/查询入口必须校验 `role==BUYER`（非 BUYER 抛 `FORBIDDEN(403)`）；订单详情/取消必须校验订单 `buyerId == 当前 userId`，越权抛 403/404。
- **下游错误翻译**：OpenFeign 对下游非 2xx 抛 `FeignException`，pay 在 `UserAbilityImpl`/`ProductAbilityImpl`（或统一 `ErrorDecoder`）**按 HTTP 状态码**翻译为 pay 自身 `PayServiceErrorCode`，不解析、不修改下游业务数字码（见 §9 总表）。
- **上游契约依赖（product 侧已实现并验证通过）**：① `getSku` 的 `SkuResponse` 新增 `productName` 字段（供快照拼接）；② 新增内部接口 `restore`（回补/补库存）。二者均已由用户拍板，product 侧已落地（product 自身 TECH/PRD 文档待补）。

### 8.5 已拍板决策速览（详见 [AIGENTS1.md](./AIGENTS1.md) §3 与三服务联调方案 §6）

| 编号 | 结论 |
|---|---|
| Q1 | 订单最少明细 ≥1（PRD 优先） |
| Q2 | 单号 = 时间戳(ms)+随机数，唯一索引兜底 |
| Q3 | 快照 `productName` = 「商品名+规格」单字段拼接（product `getSku` 增 `productName` 字段） |
| Q4 | `mock-success` 不接收金额，金额恒 = 订单总额 |
| Q5 | 扣库存 = 抛异常语义（4201/4202），pay 按 HTTP 状态码翻译 |
| Q6/N2 | 多 SKU 逐扣、任一失败回补已扣；product 增内部接口 `restore`（可选 `deductRequestId` 轻量幂等） |
| Q7 | `FAILED` 仅预留枚举、本期不触达 |
| Q8 | `buyerId = token userId` + 验 `role==BUYER` + 详情/取消校验归属 |
| Q9 | 取消订单 = 选修（依赖 `restore`，是否实现待定） |
| Q10 | `idempotentKey = orderNo` |
| Q11 | 库存双保险：交易侧前置 + 商品侧条件更新兜底 |
| N1 | 跨服务错误码按 HTTP 状态码落点、不碰下游数字码 |
| N3/N4/N6 | product 侧鉴权与接口决策（`/internal/**` 鉴权、卖家写操作验 `role==SELLER`、不新增改库存接口），已实现并验证通过 |

---

## 9. 错误码

错误码统一收口在 `common/exception/PayServiceErrorCode`（与骨架一致，**保持不变**）：

| 枚举常量 | code | 说明 |
|---|---|---|
| SUCCESS | 0 | 成功 |
| PARAM_ERROR | 400 | 参数错误 |
| UNAUTHORIZED | 401 | 未登录或登录已过期 |
| FORBIDDEN | 403 | 无权限 |
| NOT_FOUND | 404 | 资源不存在 |
| CONFLICT | 409 | 资源冲突 |
| INTERNAL_ERROR | 500 | 系统异常 |
| ORDER_NOT_FOUND | 5001 | 订单不存在 |
| PAYMENT_NOT_FOUND | 5101 | 支付单不存在 |
| STOCK_NOT_ENOUGH | 5102 | 库存不足 |
| DUPLICATE_PAY | 5103 | 重复支付 |
| INVALID_STATUS | 5104 | 非法状态 |

业务码 → HTTP 状态映射（由 `GlobalExceptionHandler` 统一转换，与骨架一致）：

| HTTP | 对应 PayServiceErrorCode |
|---|---|
| 400 | PARAM_ERROR(400)、`MethodArgumentNotValidException` |
| 401 | `TokenInterceptor` 直接拦截（无 Bearer Token 或 JWT 过期） |
| 403 | FORBIDDEN(403)（买家禁用 / role 非 BUYER） |
| 404 | NOT_FOUND(404)、ORDER_NOT_FOUND(5001)、PAYMENT_NOT_FOUND(5101) |
| 409 | CONFLICT(409)、STOCK_NOT_ENOUGH(5102)、DUPLICATE_PAY(5103)、INVALID_STATUS(5104)、`DuplicateKeyException` |
| 500 | INTERNAL_ERROR(500)、兜底 `Exception` |

跨服务错误翻译（按下游 HTTP 状态码落点，不解析、不修改下游业务数字码）：

| 上游 | 上游码 | 下游 HTTP | pay 翻译为 |
|---|---|---|---|
| user `GET /api/buyers/{id}` | 2001 BUYER_NOT_FOUND | 404 | `NOT_FOUND(404)` |
| user `GET /api/buyers/{id}` | 2002 BUYER_DISABLED | 403 | `FORBIDDEN(403)` |
| product `GET /internal/skus/{id}` | 4201 SKU_NOT_FOUND | 404 | `NOT_FOUND(404)` |
| product `POST /internal/skus/{id}/deduct` | 4202 STOCK_NOT_ENOUGH | 409 | `STOCK_NOT_ENOUGH(5102)` |
| 下游（token 未透传） | — | 401 | `UNAUTHORIZED(401)`（排查透传配置） |

---

## 10. 测试

### 10.1 四层 AAA 单测体系（参照 `05-DDD与规范.md` §六）

| 层级 | 测什么 | 写法要求 |
|---|---|---|
| 0 枚举/工具 | `OrderStatus`/`PaymentStatus` 的 `from(...)` 正常/非法值 | 纯 JUnit 5，非法值抛精确 `BizException` |
| 1 Converter | `Domain ↔ PO`、`Domain → DTO/Response` | 纯 JUnit 5 直接调 `INSTANCE`，严禁 Mock，目标 100% |
| 2 DomainService | 计价、快照、状态校验、幂等键 | 纯 JUnit 5 `assertThrows` 精确断言 PayServiceErrorCode |
| 3 Repository/编排 | `Consumer` 局部更新、分支流向与副作用阻断 | JUnit 5 + Mockito（不启 Spring），`verify(...)` / `verify(..., never())` |
| 4 集成 | Bean 装配、多表 `@Transactional` 回滚、唯一索引 409、Token 拦截 | `@SpringBootTest` + H2，严禁 Mock 数据库 |

### 10.2 六类必测场景（对应 W3 S2 评审）

| # | 场景 | 预期结果 |
|---|---|---|
| 1 | 多 SKU 服务端计价 + 改价快照 | `amount = Σ(price×qty)`；商品改价/下架后明细单价与商品名不变 |
| 2 | 买家禁用下单 | 返回 403，`ProductAbility.deductStock` 与 `OrderRepository.save` 均 `never()` |
| 3 | 库存不足下单 | 返回 409（STOCK_NOT_ENOUGH=5102），`orders`/`order_item` 无新增 |
| 4 | 重复发起支付 + 重复回调 | 两次 `POST /api/payments` 复用同一 `paymentNo`；两次 `mock-success` 均成功且只更新一次 |
| 5 | 非法状态流转 | 已 PAID/CANCELLED 订单再支付/取消、FAILED 支付单调 mock-success 均 409 |
| 6 | 扣库存成功但落单异常 | 触发补偿回补或 ERROR 告警，本地 `orders`/`order_item` 原子回滚 |

- 覆盖率：整体行 ≥ 70% / 分支 ≥ 50% 起步，结业行 ≥ 80% / 分支 ≥ 60%。
- 一条命令：`mvn -f pay-service/pom.xml clean test`。

---

## 11. 发布与回滚

- `local` 使用内存 H2（`mall_trade`），`dev` 使用 MySQL；端口 8083，Swagger `http://localhost:8083/swagger-ui.html`。
- 初始化脚本：`pay-service-server/src/main/resources/schema.sql`（3 张表）。
- 回滚：只加不删；表结构变更向后兼容；代码回滚到上一 tag。
- 观察：启动日志、`/actuator/health`、订单/支付接口。

---

## 12. 工作量

| 项 | 人日 |
|---|---|
| 领域模型 + 双状态机 + 表结构 | 1 |
| 下单（计价 + 快照 + 扣库存 + 补偿） | 2 |
| 支付（幂等三层 + mock-success） | 2 |
| 跨服务 Feign（UserProxy/ProductProxy + 透传） | 1 |
| 测试 + 文档 | 1.5 |
| 合计 | 7.5 |

---

## 13. 代码结构（7 模块，按标准包结构补齐）

```text
pay-service
├── pay-service-client           client/facade(OrderFacade、PaymentFacade) + client/request + client/response
├── pay-service-common           common/domain/response(ApiResponse)、common/model(LoginUser)、common/domain/dto(PageResult)、common/domain/constants(PageConstants)、common/enums/order(OrderStatus)、common/enums/payment(PaymentStatus)、common/exception(PayServiceErrorCode、BizException)
├── pay-service-domain           aggregate/order/{root(Order)、entity(OrderItem)、valueobject(BuyerInfo、SkuInfo)、repository(OrderRepository)}、aggregate/payment/{root(Payment)、repository(PaymentRepository)}、ability/{user、product}、service(TokenService、静态 DomainService)
├── pay-service-application      controller、facade/cmd(接口)+facade/cmd/impl、facade/query(接口)+facade/query/impl、facade/domain(接口)+facade/domain/impl、facade/impl/<聚合>(对外 @Service FacadeImpl)、converter(XxxConverter/XxxRequestConverter/XxxVOConverter)、domain/request|response(VO)、security(TokenInterceptor、UserContext)、config(GlobalExceptionHandler、WebMvcConfig)
├── pay-service-infrastructure   db/{entity(PO)、mapper、converter(POConverter)、repository(RepositoryImpl)}、security(JwtTokenService)、config
├── pay-service-infrastructure-port  ability/{user(UserAbilityImpl)、product(ProductAbilityImpl)}、rpc(UserProxy、ProductProxy、Feign RequestInterceptor)
└── pay-service-server           启动类 + application*.yml + schema.sql
```

---

## 14. 第三周作业边界（11 步标准开发顺序）

已给（骨架，保持不变）：7 个 Maven 子模块、8083 端口、`schema.sql` 3 张表、`PayServiceErrorCode(5001/5101–5104)`、`OrderStatus`/`PaymentStatus`、`OrderFacade`(4)/`PaymentFacade`(3) 与 Request/Response、`Order`/`OrderItem`/`Payment`、`OrderRepository`/`PaymentRepository`、`UserAbility`/`ProductAbility`、`BuyerInfo`/`SkuInfo`、`TokenInterceptor`/`UserContext`/`GlobalExceptionHandler`/`WebMvcConfig`、`TokenService`/`JwtTokenService`。

待补（严格按 11 步「先定义、后实现」）：

| 步 | 模块 | 内容 |
|---|---|---|
| ① | common & domain | 常量类与规范枚举 `from(...)` 已补（会话1 ✅）；新增静态 `OrderDomainService`（`calcItemAmount(long,int)→long`/`calcOrderAmount(List<OrderItem>)→long`/`assertCanPay(Order)`/`assertCanCancel(Order)`）+ `PaymentDomainService`（`assertCanMockSuccess(Payment)`/`buildIdempotentKey(String)→String`）——**只含计价、状态校验、幂等键三类纯函数，不含「快照」（快照=CmdFacade enrich）** |
| ② | client | 保持 `OrderFacade`/`PaymentFacade` 与 Request/Response 字段签名不变 |
| ③ | application | 定义 `OrderCmdFacade`（`create`/`cancel`）/`OrderQueryFacade`（`detail`/`page`）、`PaymentCmdFacade`（`create`/`mockSuccess`）/`PaymentQueryFacade`（`detail`）接口 |
| ④ | domain 服务/门面 | 定义 `OrderDomainFacade`（`createOrder`/`getOrder`/`markPaid`/`cancel`）、`PaymentDomainFacade`（`createPayment`/`getPayment`/`markSuccess`）接口（`application/facade/domain/`） |
| ⑤ | infrastructure | 定义 `OrderPO`/`OrderItemPO`/`PaymentPO`（`status` 用 String 对齐 schema VARCHAR）、空接口 `Mapper`、`MybatisPlusConfig`（`@MapperScan("com.xingyun.training.pay.infrastructure.db.mapper")` + `PaginationInnerInterceptor(DbType.MYSQL)`），校对 `schema.sql` |
| ⑥ | domain/ability | 复用 `UserAbility.getBuyer(Long)→BuyerInfo`；`ProductAbility` 改为 `getSku(Long)→SkuInfo` / `deductStock(Long,int,String deductRequestId)` / `restoreStock(Long,int,String deductRequestId)`（restoreStock 为补偿落点，新增） |
| ⑦ | 仓储落地 | 静态 `POConverter`（`enum↔String` 互转）+ `OrderRepositoryImpl`/`PaymentRepositoryImpl`；`OrderRepository.updateStatus(String orderNo, OrderStatus from, OrderStatus to)→boolean`、`PaymentRepository.updateStatus(String paymentNo, PaymentStatus from, PaymentStatus to)→boolean`（条件更新，影响行数==0 判冲突） |
| ⑧ | 跨服务落地 | port 层 `UserProxy`（`detail(Long buyerId)`）、`ProductProxy`（`getSku(Long)`/`deductStock(Long,StockDeductRequest)`/`restoreStock(Long,StockRestoreRequest)`）+ `UserAbilityImpl`/`ProductAbilityImpl` + `FeignAuthInterceptor` 透传 + 下游错误翻译（按 HTTP 状态码）；启动类加 `@EnableFeignClients(basePackages="com.xingyun.training.pay.infrastructure.port.rpc")` |
| ⑨ | 领域落地 | 实现 `OrderDomainService`/`PaymentDomainService` 规则 + `OrderDomainFacadeImpl`/`PaymentDomainFacadeImpl`（`application/facade/domain/impl/`，`@Service`） |
| ⑩ | 用例编排 | `OrderCmdFacadeImpl`/`PaymentCmdFacadeImpl`（`application/facade/cmd/impl/`，写编排方法加 `@Transactional`）+ 逐 SKU 扣减/`restoreStock` 回补补偿 + Mockito 测（`verify(..., never())`） |
| ⑪ | 入口与全测 | 拆 `@Service OrderFacadeImpl`/`PaymentFacadeImpl`（`application/facade/impl/{order,payment}/`）+ `@RestController OrderController`/`PaymentController`（VO + 静态 Converter）+ 全量集成测试 |

验收：`mvn -f pay-service/pom.xml clean test` 全绿；Swagger/curl 完成「登录 → 多 SKU 下单 → 改价后查详情快照不变 → 连点两次发起支付复用同一 paymentNo → 两次 mock-success 幂等 → 订单转 PAID」，且无 Token 401 / 买家禁用 403 / role 非 BUYER 403 / 库存不足 409 / 非法状态 409。
