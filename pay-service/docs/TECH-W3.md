# 【技术方案】第一阶段训练 · 支付服务（W3 支付域与交易闭环）V1.0

> 作者：任宇航　｜　日期：2026-12-23　｜　基线：`upstream/320250945481` @ `598cf6d`（已合并 PR #83）　｜　对齐文档：支付服务 PRD V1.1、W3 支付域与交易闭环课件、支付域业务速查、DDD 与工程规范

## 0. 基线与前置约束

基线 `user-service` 登录 Token 的 `sub` 与 `userId` 均为 `accountId`，不等于 `buyerId`。方案在 user-service 新增只读内部接口 `GET /internal/buyers/current`（透传 Bearer，校验 `role = BUYER` 且账号、买家均启用），pay-service 通过 `UserAbility.currentBuyer()` 取当前 `buyerId`；不改登录响应与 JWT claim。该改动需评审确认，单独提交、单独回归。

商品服务当前只有 `GET /internal/skus/{skuId}` 与 `POST /internal/skus/{skuId}/deduct`，没有回补接口，且 `deduct` 非幂等。为支持失败补偿与安全重试，设计在 product-service 新增两个幂等内部接口：`POST /internal/skus/{skuId}/deduct`（请求增加 `bizNo`）与 `POST /internal/skus/{skuId}/restore`，用 `stock_change_log` 的唯一索引保证同一 `bizNo + skuId + 操作类型` 只生效一次；pay-service 在扣减部分失败或落单失败时调用 `restore`，回补仍失败则写入本地补偿任务并由定时任务重试。product-service 的该改动与 user-service 的当前买家接口一样，需要评审确认并单独回归。

## 1. 范围与依赖

- 服务：`pay-service`（8083，`mall_trade`）；依赖 `user-service`（8081）与 `product-service`（8082）。
- 覆盖：多 SKU 下单（服务端计价、商品快照、扣库存）、订单详情/分页、发起支付、支付查询、`mock-success`、订单/支付双状态机、支付幂等、库存扣减/回补幂等、部分失败补偿与重试。
- 跨服务改动：user-service 新增 `GET /internal/buyers/current`；product-service 的 `deduct` 增加 `bizNo` 幂等参数并新增幂等 `restore` 接口；两者均需评审确认、单独回归。
- 基于现有七模块骨架增量实现，不改变对外路径与契约字段。

## 2. 术语

| 术语 | 说明 |
|---|---|
| Order（订单） | 买家一次购买行为的交易主记录，含订单号、买家 ID、状态、总金额（`Long` 分）与时间 |
| OrderItem（订单明细） | 订单内单个 SKU 购买条目，保存下单瞬间商品名、成交单价、数量与金额小计快照 |
| Payment（支付单） | 针对一笔待支付订单发起的模拟支付记录，一笔订单最多一条支付单 |
| 商品快照 | 下单瞬间固化的 `productName`、`price`；后续改价/改名/下架不影响历史订单 |
| 幂等 | 重复点击或重复回调时最终业务状态一致，不重复建单、不重复扣款、不重复改状态 |
| 服务端计价 | 订单金额只由服务端按实时 SKU 单价 × 数量求和，请求不接收也不信任任何前端金额 |
| 跨服务补偿 | 远程扣库存已提交而本地落单失败时，调用商品侧幂等回补接口退还库存；回补失败写入补偿任务重试 |
| 库存变更幂等 | 同一 `bizNo + skuId + 操作类型` 的扣减或回补只生效一次，重复请求返回首次成功结果 |

## 3. 需求与范围

依据 [PRD](PRD.md) 与 [W3 课件](../../course/weeks/W3-支付域与交易闭环.md)：

- **做**：多 SKU 下单（买家启用校验、SKU 上架/库存校验、服务端计价、快照、扣库存）；订单详情与买家分页；发起支付（复用 `INIT` 单、唯一索引兜底）；支付查询；`mock-success` 幂等回调并联动订单转 `PAID`；订单/支付双状态机；库存回补与补偿任务；取消未支付订单（选修）。
- **不做**：真实第三方支付渠道、退款、售后、分账结算、履约物流、优惠券、多币种/对账、Seata 分布式事务、RocketMQ、Redis 分布式锁。

### 3.1 对外接口清单（全部需 Bearer Token）

| 方法 | 路径 | 说明 | 关键错误码 |
|---|---|---|---|
| `POST` | `/api/orders` | 下单：服务端计价 + 快照 + 扣库存 + 落单 | 400 / 401 / 403 / 409 / 503 |
| `GET` | `/api/orders/{orderNo}` | 订单详情（含明细快照，仅本人） | 401 / 403 / 404 |
| `GET` | `/api/orders/page` | 当前买家订单分页（支持 `status`） | 400 / 401 |
| `POST` | `/api/payments` | 发起支付（复用 `INIT` 单 + 唯一索引防重） | 400 / 401 / 403 / 404 / 409 |
| `GET` | `/api/payments/{paymentNo}` | 支付单查询（仅订单归属买家） | 401 / 403 / 404 |
| `POST` | `/api/payments/{paymentNo}/mock-success` | 模拟支付成功（幂等回调 + 订单转 `PAID`） | 401 / 403 / 404 / 409 |
| `POST` | `/api/orders/{orderNo}/cancel` | 取消未支付订单（选修，具备回补接口后可实现） | 401 / 403 / 404 / 409 / 503 |

内部回调（不对外暴露，供渠道/测试使用）：`POST /internal/payments/{paymentNo}/callback`，请求体 `{ "status": "SUCCESS" | "FAILED" }`，与 `mock-success` 共用同一回调处理器。

### 3.2 错误码与 HTTP 映射

沿用并补齐 `common.api.ErrorCode`：

| 业务码 | 枚举 | 含义 | HTTP |
|---|---|---|---|
| 0 | SUCCESS | 成功 | 200 |
| 400 | PARAM_ERROR | 参数/入参规则不合法（含 SKU 不存在/已下架） | 400 |
| 401 | UNAUTHORIZED | 未登录或 Token 失效/解析失败 | 401 |
| 403 | FORBIDDEN | 买家不存在/已禁用、非本人订单、越权操作 | 403 |
| 404 | NOT_FOUND | 通用资源不存在 | 404 |
| 409 | CONFLICT | 通用冲突（如唯一键冲突兜底） | 409 |
| 500 | INTERNAL_ERROR | 系统异常（含落单异常） | 500 |
| 503 | SERVICE_UNAVAILABLE | 下游 user/product 服务或支付渠道查询无实例、超时、连接失败或不可用 | 503 |
| 5001 | ORDER_NOT_FOUND | 订单不存在 | 404 |
| 5101 | PAYMENT_NOT_FOUND | 支付单不存在 | 404 |
| 5102 | STOCK_NOT_ENOUGH | 库存不足（商品侧 4202 映射） | 409 |
| 5103 | DUPLICATE_PAY | 重复支付（订单已有不可复用的支付单） | 409 |
| 5104 | INVALID_STATUS | 非法状态流转 | 409 |

`GlobalExceptionHandler` 的约束：

- `BizException` 按上表映射 HTTP；`DuplicateKeyException`：订单号/支付单号冲突按业务重查或 `CONFLICT(409)`，支付 `uk_payment_order` 冲突由 `PaymentCmdFacadeImpl` 捕获后按幂等语义重查复用。
- 覆盖 `MethodArgumentNotValidException`、`BindException`、`ConstraintViolationException`、`HttpMessageNotReadableException`、`MethodArgumentTypeMismatchException`、`MissingServletRequestParameterException`，统一映射 `PARAM_ERROR(400)`。
- Spring MVC 的 `ObjectMapper` 禁用 `DeserializationFeature.ACCEPT_FLOAT_AS_INT`，`quantity`、分页参数等不得静默截断小数；JSON 语法/类型错误返回 400，不落入 500。
- `FeignException` 在 `infrastructure-port` 的 Proxy 层按语义转换，不能把下游 503 兜底为 500；不能把下游 401/403 误转为 404。

## 4. 领域模型与聚合边界

`Order` 与 `Payment` 两个聚合通过 `orderNo` 关联，互不持有对方实体；`OrderItem` 是 `Order` 聚合内实体。

| 聚合根 | 聚合内对象 | 对应表 | 关键规则 |
|---|---|---|---|
| `Order` | `OrderItem`（快照） | `orders` + `order_item` | 订单号唯一；金额 = 明细金额之和；状态 `CREATED → PAID`（支付成功）/`CREATED → CANCELLED`（取消，选修）；`PAID`/`CANCELLED` 为终态 |
| `Payment` | — | `payment` | 支付单号唯一；一笔订单最多一条支付单（`uk_payment_order`）；金额只取订单总金额；状态 `INIT → SUCCESS`/`INIT → FAILED`，`SUCCESS`/`FAILED` 为终态 |

### 4.1 枚举与值对象

- `OrderStatus`、`PaymentStatus` 保持骨架枚举值，补充严格解析方法 `from(String)`：合法值之外（含空串、大小写错误、未知值）一律抛 `BizException(PARAM_ERROR)`，禁止静默 fallback。
- 金额统一使用 `Long` 分，禁止 `double`/`BigDecimal` 对外传输；计价时使用 `Math.multiplyExact(price, quantity)` 与 `Math.addExact` 防溢出，溢出/非正价格/非正数量统一 `PARAM_ERROR`。
- `Quantity` 校验：请求数量为整数且 `>= 1`，由 Bean Validation 与领域校验双重保证。

### 4.2 双有限状态机

```mermaid
stateDiagram-v2
    state "订单状态机 (OrderStatus)" as OrderSM {
        [*] --> CREATED: 下单成功
        CREATED --> PAID: mock-success 回调成功
        CREATED --> CANCELLED: 取消未支付订单（选修）
        PAID --> [*]
        CANCELLED --> [*]
    }
```

```mermaid
stateDiagram-v2
    state "支付状态机 (PaymentStatus)" as PaySM {
        [*] --> INIT: 发起支付
        INIT --> SUCCESS: 回调/主动查询确认成功
        INIT --> FAILED: 回调/主动查询确认失败
        FAILED --> SUCCESS: 对账修正（仅主动查询确认成功）
        SUCCESS --> [*]
        FAILED --> [*]
    }
```

`FAILED -> SUCCESS` 只允许在“矛盾回调 + 主动查询确认平台终态为 SUCCESS”时触发，并写入对账日志；正常回调不执行该流转。`SUCCESS` 不自动回退，若主动查询返回 FAILED，保留本地 SUCCESS 并记录对账异常，人工处理。

### 4.3 静态 DomainService 纯函数

`OrderDomainService` / `PaymentDomainService` 放在 `domain/service`，零 Spring、零 MyBatis、零仓储依赖，便于纯 JUnit 5 单测：

```java
public static void assertCanPay(Order order) {
    if (order.getStatus() != OrderStatus.CREATED) {
        throw new BizException(ErrorCode.INVALID_STATUS, "仅待支付订单允许发起支付");
    }
}

public static void assertCanMockSuccess(Payment payment) {
    if (payment.getStatus() == PaymentStatus.FAILED) {
        throw new BizException(ErrorCode.INVALID_STATUS, "失败支付单不可转为成功");
    }
}
```

状态/错误码矩阵（正常状态机非法流转保持原状态并返回 409；矛盾回调先主动查询渠道终态，`FAILED -> SUCCESS` 仅在对账确认后发生）：

| 操作 | 当前状态 | 结果 |
|---|---|---|
| 发起支付 `POST /api/payments` | 订单 `CREATED` 且无支付单 | 创建 `INIT` 支付单，返回 `paymentNo` |
| 发起支付 | 订单 `CREATED` 且已有 `INIT` 支付单 | 幂等复用，返回同一 `paymentNo` |
| 发起支付 | 订单 `CREATED` 且已有 `SUCCESS` 支付单 | `DUPLICATE_PAY(5103)` / 409 |
| 发起支付 | 订单 `CREATED` 且已有 `FAILED` 支付单 | `DUPLICATE_PAY(5103)` / 409（唯一索引保证不能新建第二条） |
| 发起支付 | 订单 `PAID` | `INVALID_STATUS(5104)` / 409 |
| 发起支付 | 订单 `CANCELLED` | `INVALID_STATUS(5104)` / 409 |
| 回调 | 支付单 `INIT`，通知 `SUCCESS` | 支付单 `SUCCESS`，订单同步 `PAID` |
| 回调 | 支付单 `INIT`，通知 `FAILED` | 支付单 `FAILED`，订单保持 `CREATED` |
| 回调 | 支付单 `SUCCESS`，通知 `SUCCESS` | 幂等返回成功，不重复更新 |
| 回调 | 支付单 `FAILED`，通知 `FAILED` | 幂等返回失败 |
| 回调 | 支付单 `FAILED`，通知 `SUCCESS` | 主动查询；查询 `SUCCESS` 则对账修正为 `SUCCESS` + 订单 `PAID`；查询 `FAILED` 返回 409 `INVALID_STATUS(5104)` |
| 回调 | 支付单 `SUCCESS`，通知 `FAILED` | 主动查询；查询 `SUCCESS` 保持；查询 `FAILED` 不回退订单，返回 409 并记录对账异常 |
| 回调 | 支付单 `INIT` 但订单非 `CREATED` | `INVALID_STATUS(5104)` / 409，事务回滚 |
| 取消订单（选修） | 订单 `CREATED` | 订单 `CANCELLED` + 调用幂等 `restore` 回补库存 |
| 取消订单（选修） | 订单 `PAID` / `CANCELLED` | `INVALID_STATUS(5104)` / 409 |

### 4.4 服务端计价与商品快照

- `CreateOrderRequest` 只接收 `items[{skuId, quantity}]`，**不接收任何金额字段**；即使调用方额外传入 `amount`/`price` 也被忽略且不参与计算。
- 下单时校验 `items` 内 `skuId` 不重复：同一 SKU 出现多行直接返回 `PARAM_ERROR(400)`（“购买清单存在重复 SKU”），不做隐式合并，避免重复扣减、快照归属和数量语义歧义。
- 对每个 SKU 调用商品服务内部查询获取 `price`、`productStatus`、`status`、`stock`、`available`：
  - `productStatus != ON` 或 `status != 1` 或 `available != true` 或 `stock < quantity` 均为不可售；不存在/不可售按业务规则拒绝，库存不足返回 `STOCK_NOT_ENOUGH(5102)` / 409。
- `itemAmount = price * quantity`，`orderAmount = Σ itemAmount`；将 `productName`、`price`、`quantity`、`amount` 写入 `OrderItem` 快照。`productName` 取 `GET /api/products/{id}` 返回的 `name`（同一 `productId` 在单次下单内缓存复用），只存商品名、不拼接规格；详情 404 时降级为 `sku.spec`，`name` 超过 `order_item.product_name` 的 128 字符时返回 `PARAM_ERROR(400)`，不静默截断。后续商品改价、改名或下架，订单详情只读快照，不回查商品服务最新数据。
- 订单号在调用商品服务前生成，并作为 `bizNo` 传给 `deductStock` / `restoreStock`；同一 `bizNo + skuId` 的扣减和回补在商品侧幂等，重复调用不重复变更库存。
- 订单号/支付单号由服务端生成（如 `ORD`/`PAY` + 时间戳 + 随机段），数据库唯一索引兜底碰撞；`idempotentKey` 固定为对应 `orderNo`（用于审计与排查，支付防重主约束仍是 `uk_payment_order(order_no)`）。

### 4.5 支付回调与矛盾通知对账

统一回调处理器 `PaymentCallbackCmdFacade.handle(paymentNo, notifiedStatus)`，`mock-success` 与内部回调共用。

| 本地状态 | 通知状态 | 处理 |
|---|---|---|
| `INIT` | `SUCCESS` / `FAILED` | 条件更新 `INIT -> 通知状态`；`SUCCESS` 同事务将订单 `CREATED -> PAID` |
| `SUCCESS` | `SUCCESS` | 幂等返回成功 |
| `FAILED` | `FAILED` | 幂等返回失败 |
| `SUCCESS` | `FAILED` | 矛盾通知：主动调用 `PaymentChannelAbility.query(paymentNo)` 查询平台终态 |
| `FAILED` | `SUCCESS` | 矛盾通知：同上 |

矛盾处理规则：

1. 主动查询在本地事务外执行，避免远程调用占用数据库连接。
2. 查询终态 `SUCCESS`：本地 `FAILED` 时执行对账修正 `FAILED -> SUCCESS`，并将订单 `CREATED -> PAID`；本地 `SUCCESS` 保持不变；写对账日志。
3. 查询终态 `FAILED`：本地 `FAILED` 保持不变；本地 `SUCCESS` 不自动回退订单，记录 `ERROR` 对账异常并返回 409。
4. 查询超时/不可用：保持本地状态，记录 `QUERY_FAILED`，返回 503，由渠道重试。
5. 并发回调：状态更新使用 `WHERE status = 期望值` 条件更新；影响行数为 0 时重查，再按上表幂等处理。

### 4.6 库存扣减与回补幂等

商品侧新增 `stock_change_log`，唯一索引 `uk_stock_change(biz_no, sku_id, change_type)`；日志行只与库存变更在同一个商品库本地事务内提交。

扣减 `deductStock(bizNo, skuId, quantity)`：

1. 插入 `(bizNo, skuId, DEDUCT, quantity)`；唯一键冲突时查询原记录：数量一致返回成功，数量不一致返回 409。
2. 条件更新 `stock = stock - quantity`，要求 SKU 启用、商品 `ON`、`stock >= quantity`；影响行数为 0 时返回 4202/4201，事务回滚，日志不落库。
3. 成功提交；重复调用直接返回成功，不重复扣减。

回补 `restoreStock(bizNo, skuId, quantity)`：

1. 插入 `(bizNo, skuId, RESTORE, quantity)`；重复或数量不一致按扣减同样规则处理。
2. 更新 `stock = stock + quantity`，不校验商品上下架和 SKU 启停；历史订单取消或失败补偿即使已下架也应归还库存。
3. 成功提交；重复调用不重复加库存。

pay-service 补偿：

- 下单过程中记录已成功扣减的 `deducted` 列表；部分 SKU 扣减失败或落单失败时，逆序调用 `restoreStock(orderNo, skuId, quantity)`。
- 回补失败写入 `stock_compensation_task`，使用 `REQUIRES_NEW` 独立事务提交，状态 `PENDING`；定时任务用同一 `orderNo` 重试，达到重试上限置 `FAILED` 并告警。
- 商品侧幂等保证定时任务重复调用不会重复回补。

## 5. 分层结构与关键类

沿用骨架七模块，按 DDD 与 W2 已落地风格补齐：

```text
pay-service
├── pay-service-common        ErrorCode/BizException/ApiResponse/PageResult/OrderStatus/PaymentStatus/LoginUser
├── pay-service-client        OrderFacade/PaymentFacade + Request/Response（对外契约，保持字段与路径）
├── pay-service-domain        零 Spring/零 MyBatis：model(order,payment,BaseEntity) + service(静态规则) + repository 接口 + ability 端口 + valueobject
├── pay-service-application   controller + domain.request/response VO + converter(静态 INSTANCE) + facade/impl + facade/cmd + facade/query + facade/domain + config + security
├── pay-service-infrastructure MyBatis-Plus：PO/Mapper/POConverter/RepositoryImpl + JwtTokenService
├── pay-service-infrastructure-port UserProxy/ProductProxy、PaymentChannelProxy、Ability 实现、Feign 配置
└── pay-service-server        启动类(@EnableFeignClients/@EnableScheduling) + application*.yml + schema.sql + OpenAPI 配置
```

| 层 | 关键类 | 职责 |
|---|---|---|
| Controller | `OrderController` / `PaymentController` | 仅接收 `RequestVO`、`@Valid` 校验、调用 Facade、`ResponseVO` 输出；不直接复用 client `Request/Response` 作为 HTTP 出入参 |
| Facade | `OrderFacadeImpl` / `PaymentFacadeImpl`（仅 `@Service`） | 实现 client 契约接口，做参数/响应包装与门面编排，**不再挂 `@RestController`** |
| CmdFacade | `OrderCmdFacadeImpl` / `PaymentCmdFacadeImpl` / `PaymentCallbackCmdFacade` | 写用例编排：远程能力调用、库存补偿、回调对账、幂等与条件更新；写方法统一 `@Transactional(rollbackFor = Exception.class)` |
| QueryFacade | `OrderQueryFacadeImpl` / `PaymentQueryFacadeImpl` | 订单详情（含快照）、买家分页（状态/分页校验）、支付单查询与归属校验 |
| DomainFacade | `OrderDomainFacadeImpl` / `PaymentDomainFacadeImpl` | 每门面只操作一个聚合：仓储解包、状态机调用、条件流转、持久化；必要时暴露事务方法 |
| DomainService | `OrderDomainService` / `PaymentDomainService` | 纯静态：计价、快照构建、数量校验、状态流转、回调终态判定与幂等键规则 |
| Converter | `OrderRequestConverter` / `OrderVOConverter` / `PaymentRequestConverter` / `PaymentVOConverter` / `OrderPOConverter` / `PaymentPOConverter` | MapStruct `@Mapper(builder = @Builder(disableBuilder = true))` + `INSTANCE = Mappers.getMapper(...)`；禁止 Spring 注入、手写替代转换器 |
| Repository | `OrderRepositoryImpl` / `PaymentRepositoryImpl` / `StockCompensationTaskRepositoryImpl` | 单表 Mapper 读写；订单主+明细同事务插入与组装查询；条件状态更新返回影响行数；补偿任务分页重试 |
| Ability | `UserAbility`、`ProductAbility`、`PaymentChannelAbility` | `currentBuyer()`；`deductStock(bizNo, skuId, qty)` / `restoreStock(bizNo, skuId, qty)`；`query(paymentNo)` 查询渠道终态；实现与 Proxy 在 `infrastructure-port` |
| Compensation | `StockCompensationService` / `StockCompensationRetryJob` | 回补失败落任务（`REQUIRES_NEW`）、定时重试、超过上限告警；重试使用同一 `orderNo` |
| Security/Config | `TokenInterceptor` / `UserContext` / `GlobalExceptionHandler` / `WebMvcConfig` / `OpenApiConfig` / `UserFeignConfiguration` | Token 解析与清理、异常映射、Swagger Bearer 安全配置、Feign Token 透传与超时 |

**分层红线**：

- `domain` 零 Spring/MyBatis；VO/Request/Domain/PO 不混用；Controller 不做业务逻辑，DomainFacade 不接收 Request/Response/VO/PO。
- 同层不互调；Controller 只调用 Facade；Cmd/Query 通过 DomainFacade/Ability 访问仓储与远程能力。
- 事务约定：写操作用例在 `CmdFacadeImpl` 的写编排方法上声明 `@Transactional(rollbackFor = Exception.class)`；`OrderCmdFacadeImpl.create` 的事务只保证 `mall_trade` 的 `orders` / `order_item` 原子提交或回滚，**不能回滚已 COMMIT 的远程扣库存**，失败按 7.7 调用幂等 `restore` 并落补偿任务。`OrderDomainFacadeImpl.save`、`PaymentDomainFacadeImpl` 的状态流转作为被调用方加入当前事务，不重复声明独立事务；禁止同类 `this.xxx()` 自调用绕过代理。支付创建/回调按 `PaymentCmdFacadeImpl` 本地事务执行。

## 6. 表结构与持久化

`schema.sql` 保持现有表结构为主，字段全部沿用骨架约定（时间戳毫秒、金额 `BIGINT` 分、`version` 乐观字段）：

### orders

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键自增 |
| order_no | varchar(64) | 订单号，非空；唯一索引 `uk_orders_no` |
| buyer_id | bigint | 买家 ID（来自 `currentBuyer().buyerId`，不是 Token 的 `accountId`） |
| status | varchar(16) | `CREATED` / `PAID` / `CANCELLED` |
| amount | bigint | 服务端计算总金额（分） |
| created_at / updated_at / version | bigint / bigint / int | 审计与版本 |

索引：`uk_orders_no(order_no)`；`idx_orders_buyer_status(buyer_id, status)` 支撑买家分页与状态筛选。

### order_item

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键自增 |
| order_no | varchar(64) | 所属订单号；索引 `idx_order_item_order(order_no)` |
| sku_id | bigint | SKU ID |
| product_name | varchar(128) | 下单瞬间商品名快照，非空 |
| price | bigint | 下单瞬间成交单价快照（分） |
| quantity | int | 购买数量，`>= 1` |
| amount | bigint | 明细小计快照（分） |

### payment

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键自增 |
| payment_no | varchar(64) | 支付单号，唯一索引 `uk_payment_no` |
| order_no | varchar(64) | 订单号，**唯一索引 `uk_payment_order(order_no)` 保证一笔订单最多一条支付单** |
| amount | bigint | 支付金额，直接取订单 `amount` |
| status | varchar(16) | `INIT` / `SUCCESS` / `FAILED` |
| idempotent_key | varchar(128) | 幂等键，保存为对应 `orderNo`，用于审计追踪 |
| created_at / updated_at / version | bigint / bigint / int | 审计与版本 |

### stock_change_log（product-service）

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键自增 |
| biz_no | varchar(64) | 业务幂等键，下单场景使用 `orderNo` |
| sku_id | bigint | SKU ID |
| change_type | varchar(16) | `DEDUCT` / `RESTORE` |
| quantity | int | 变更数量，`>= 1` |
| created_at | bigint | 创建时间（毫秒） |

唯一索引：`uk_stock_change(biz_no, sku_id, change_type)`；同一业务单同一 SKU 的扣减、回补各只允许成功一次。日志行与库存更新在同一商品库事务内提交。

### payment_callback_log（pay-service）

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键自增 |
| payment_no | varchar(64) | 支付单号 |
| notified_status | varchar(16) | 回调通知状态：`SUCCESS` / `FAILED` |
| local_status_before | varchar(16) | 处理前本地状态 |
| query_status | varchar(16) | 主动查询返回的渠道终态，可空 |
| result | varchar(32) | `APPLIED` / `IDEMPOTENT` / `RECONCILED` / `CONFLICT` / `QUERY_FAILED` |
| created_at | bigint | 创建时间（毫秒） |

### stock_compensation_task（pay-service）

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键自增 |
| order_no | varchar(64) | 订单号，同时作为回补 `bizNo` |
| sku_id | bigint | SKU ID |
| quantity | int | 待回补数量 |
| scene | varchar(32) | `PARTIAL_DEDUCT_FAIL` / `ORDER_SAVE_FAIL` / `CANCEL` |
| status | varchar(16) | `PENDING` / `SUCCESS` / `FAILED` |
| retry_count | int | 已重试次数 |
| next_retry_at | bigint | 下次重试时间（毫秒） |
| last_error | varchar(512) | 最近一次失败原因 |
| created_at / updated_at / version | bigint / bigint / int | 审计与版本 |

唯一索引：`uk_stock_comp(order_no, sku_id)`；同一订单同一 SKU 只保留一条补偿任务。

持久化要点：

- 修改订单/支付状态不得整对象覆盖写回；使用语义化条件更新：
  - `UPDATE payment SET status = 'SUCCESS', updated_at = ? WHERE payment_no = ? AND status = 'INIT'`
  - `UPDATE orders SET status = 'PAID', updated_at = ? WHERE order_no = ? AND status = 'CREATED'`
  - 取消：`UPDATE orders SET status = 'CANCELLED', updated_at = ? WHERE order_no = ? AND buyer_id = ? AND status = 'CREATED'`
- 条件更新返回 `int` 影响行数；影响行数 `0` 时重新查询区分“已被并发流转为终态（幂等/冲突）”与“记录不存在”，不得静默当作成功。
- 回调对账：`payment_callback_log` 记录每次通知；对账修正 `FAILED -> SUCCESS` 仍用条件更新，且同时写 `RECONCILED` 结果。
- 补偿任务：回补失败以 `REQUIRES_NEW` 写入 `stock_compensation_task`，定时任务按 `next_retry_at` 取 `PENDING` 记录重试；成功后置 `SUCCESS`，超过上限置 `FAILED` 并告警。
- 商品侧 `stock_change_log` 与库存更新在 product-service 的 `schema.sql` / 本地事务内实现，pay-service 不直接读写商品库。
- `OrderDomainFacadeImpl.save(order)` 在 `OrderCmdFacadeImpl.create` 的事务内插入 `orders` 与全部 `order_item`，任一明细插入失败整单回滚，禁止残留半截订单。
- 订单分页按 `created_at DESC, id DESC` 稳定排序；`status` 非法值返回 400，`page >= 1`、`1 <= size <= 100`，越界返回 400。
- H2（`MODE=MySQL`）与 MySQL 下条件更新/唯一索引行为需一致；`schema.sql` 保留每次启动重建的简化方式，MySQL 环境通过 `application-mysql.yml` 关闭初始化脚本。

## 7. 核心流程

### 7.1 下单业务流程图

```mermaid
flowchart TD
    A["POST /api/orders（Bearer Token + items）"] --> B{"Token 有效？"}
    B -->|否| X401["401 UNAUTHORIZED"]
    B -->|是| C{"role = BUYER？"}
    C -->|否| X403R["403 FORBIDDEN"]
    C -->|是| D["调用 user-service /internal/buyers/current 解析当前买家"]
    D -->|买家不存在 / 账号或买家禁用| X403["403 FORBIDDEN，不扣库存"]
    D -->|下游不可用 / 超时| X503["503 SERVICE_UNAVAILABLE"]
    D -->|买家启用| E{"items 非空、元素非空、quantity>=1、skuId 不重复？"}
    E -->|否| X400["400 PARAM_ERROR"]
    E -->|是| F["逐个查询内部 SKU 与商品信息"]
    F -->|SKU 不存在 / 非 ON / 禁用| X400S["400 PARAM_ERROR，不扣库存、不落单"]
    F -->|库存不足| X5102["409 STOCK_NOT_ENOUGH"]
    F -->|全部可售| G["服务端计价 Σ(price×qty) + 构建商品快照"]
    G --> H["逐个调用内部扣库存（bizNo=orderNo，条件更新 + 幂等日志）"]
    H -->|任一失败或下游不可用| H1["不落单；逆序调用 restore 回补已扣 SKU；回补失败写补偿任务并告警"]
    H -->|全部成功| I["本地事务写 orders + order_item"]
    I -->|落单异常| I1["本地事务回滚；逆序 restore 全部已扣 SKU；失败写补偿任务；返回 500"]
    I -->|成功| OK["200 返回 OrderResponse（CREATED）"]
```

### 7.2 支付业务流程图

```mermaid
flowchart TD
    A["POST /api/payments（orderNo）"] --> B{"Token/买家身份有效？"}
    B -->|否| X401["401 UNAUTHORIZED / 403 FORBIDDEN"]
    B -->|是| C{"订单存在且属于当前买家？"}
    C -->|不存在| X404["404 ORDER_NOT_FOUND(5001)"]
    C -->|非本人| X403["403 FORBIDDEN"]
    C -->|是| D{"订单状态？"}
    D -->|PAID| X5104A["409 INVALID_STATUS(5104)"]
    D -->|CANCELLED| X5104C["409 INVALID_STATUS(5104)"]
    D -->|CREATED| E{"按 orderNo 查询已有支付单"}
    E -->|INIT| R1["复用并返回原 paymentNo"]
    E -->|SUCCESS| X5103["409 DUPLICATE_PAY(5103)"]
    E -->|FAILED| X5103B["409 DUPLICATE_PAY(5103)"]
    E -->|无记录| F["创建 Payment：amount=order.amount, status=INIT, idempotentKey=orderNo"]
    F --> G{"插入结果"}
    G -->|成功| R2["200 返回 paymentNo + INIT"]
    G -->|唯一索引冲突| H["重查 orderNo 对应支付单"]
    H -->|INIT| R1
    H -->|SUCCESS| X5103
    H -->|FAILED| X5103B
```

### 7.3 跨服务下单时序图（分段查看，标注补偿边界）

下单横跨 pay-service、user-service、product-service 三个服务，按时序拆成 4 段；点击节点或链接可跳转。

```mermaid
flowchart LR
    S1["① 入口与身份解析<br/>pay ⇄ user"] --> S2["② SKU 查询与计价<br/>pay ⇄ product"]
    S2 --> S3["③ 扣库存与落单<br/>补偿边界"]
    S3 --> S4["④ 返回结果"]
    click S1 href "#seq-1"
    click S2 href "#seq-2"
    click S3 href "#seq-3"
    click S4 href "#seq-4"
```

[① 入口与身份解析](#seq-1) → [② SKU 查询与服务端计价](#seq-2) → [③ 扣库存与落单](#seq-3) → [④ 返回结果](#seq-4)

<a id="seq-1"></a>
#### 7.3.1 ① 入口与身份解析（pay-service → user-service）

```mermaid
sequenceDiagram
    actor Buyer as 买家调用方
    participant Ctrl as OrderController
    participant Facade as OrderFacadeImpl
    participant Cmd as OrderCmdFacadeImpl
    participant UserA as UserAbilityImpl
    participant UserP as UserProxy
    participant UserS as user-service(8081)

    Buyer->>Ctrl: POST /api/orders（Authorization + items）
    Ctrl->>Ctrl: TokenInterceptor 校验 Bearer；@Valid + 严格 JSON/类型校验
    Ctrl->>Facade: create(CreateOrderRequest)
    Facade->>Cmd: createOrder(request)
    Cmd->>Cmd: 校验 UserContext.role == BUYER，否则 403
    Cmd->>UserA: currentBuyer()
    UserA->>UserP: GET /internal/buyers/current（无参）
    Note over UserP,UserS: RequestInterceptor 透传 Authorization Header
    alt 买家不存在 / 账号或买家禁用 / 角色非 BUYER
        UserS-->>UserP: 403（或 200 + status=0，由 Ability 统一判定）
        UserP-->>UserA: BizException(FORBIDDEN)
        Cmd-->>Buyer: 403 FORBIDDEN，未查询 SKU、未扣库存
    else 下游不可用
        UserS-->>UserP: 超时 / 无实例 / 503
        UserP-->>UserA: BizException(SERVICE_UNAVAILABLE)
        Cmd-->>Buyer: 503 SERVICE_UNAVAILABLE
    else 买家启用
        UserS-->>UserP: BuyerInfo(buyerId, accountId, name, status)
        UserP-->>UserA: BuyerInfo
        UserA-->>Cmd: buyerId（后续订单归属以它为准）
        Note over Cmd: 继续 ② SKU 查询与服务端计价
    end
```

下一步：[② SKU 查询与服务端计价 →](#seq-2)

<a id="seq-2"></a>
#### 7.3.2 ② SKU 查询与服务端计价（pay-service → product-service）

```mermaid
sequenceDiagram
    participant Cmd as OrderCmdFacadeImpl
    participant ProdA as ProductAbilityImpl
    participant ProdP as ProductProxy
    participant ProdS as product-service(8082)

    Cmd->>Cmd: 校验 items 非空、元素非空、quantity>=1、skuId 不重复
    loop 每个 SKU
        Cmd->>ProdA: getSku(skuId)
        ProdA->>ProdP: GET /internal/skus/{skuId}（透传 Authorization）
        ProdP->>ProdS: 查询实时 SKU
        alt 不存在 / 已下架 / SKU 禁用
            ProdS-->>ProdP: 404/4201 或不可售
            ProdP-->>Cmd: BizException(PARAM_ERROR)
            Cmd-->>Cmd: 终止下单，不扣库存、不落单
        else 库存不足
            ProdS-->>ProdP: 200，stock < quantity
            ProdP-->>Cmd: BizException(STOCK_NOT_ENOUGH)
            Cmd-->>Cmd: 终止下单，不扣库存、不落单
        else 可售
            ProdS-->>Cmd: SkuResponse(price/productStatus/status/stock/available)
            Cmd->>ProdA: detail(productId)（同一 productId 单次缓存）
            ProdA->>ProdP: GET /api/products/{id}（透传 Authorization）
            ProdP->>ProdS: 查询商品名
            ProdS-->>Cmd: ProductResponse(name)
            Cmd->>Cmd: itemAmount = price×quantity；记录 productName/price/quantity/amount 快照
        end
    end
    Cmd->>Cmd: totalAmount = Σ itemAmount（Long 分，溢出保护）
```

下一步：[③ 扣库存与落单 →](#seq-3)

<a id="seq-3"></a>
#### 7.3.3 ③ 扣库存与落单（补偿边界）

```mermaid
sequenceDiagram
    participant Cmd as OrderCmdFacadeImpl
    participant ProdA as ProductAbilityImpl
    participant ProdP as ProductProxy
    participant ProdS as product-service(8082)
    participant OrderDF as OrderDomainFacadeImpl
    participant OrderRepo as OrderRepository

    loop 每个 SKU 依次扣库存
        Cmd->>ProdA: deductStock(orderNo, skuId, quantity)
        ProdA->>ProdP: POST /internal/skus/{skuId}/deduct {bizNo, quantity}
        ProdP->>ProdS: 幂等日志 + 条件 UPDATE（ON + SKU启用 + 库存足够）
        alt 任一 SKU 扣减失败
            ProdS-->>ProdP: 409/4202 或 404/4201
            ProdP-->>Cmd: BizException
            Note over Cmd: 逆序回补已成功扣减的 SKU
            loop 已扣列表（逆序）
                Cmd->>ProdA: restoreStock(orderNo, skuId, quantity)
                ProdA->>ProdP: POST /internal/skus/{skuId}/restore {bizNo, quantity}
                ProdP->>ProdS: 幂等日志 + stock += quantity
                alt 回补失败
                    Cmd->>Cmd: 写入 stock_compensation_task(PENDING) + ERROR
                end
            end
            Cmd-->>Cmd: 原错误上抛；终止循环，orders/order_item 无写入
        end
    end
    Note over Cmd,OrderRepo: 补偿边界：商品库存已 COMMIT；本地事务只能回滚 mall_trade
    Cmd->>OrderDF: save(order)（加入 create 事务）
    OrderDF->>OrderRepo: 同一本地事务插入 orders + order_item 快照
    alt 本地落单异常
        OrderRepo-->>OrderDF: 异常，本地事务回滚
        OrderDF-->>Cmd: 异常向上抛出
        loop 全部已扣 SKU（逆序）
            Cmd->>ProdA: restoreStock(orderNo, skuId, quantity)
            alt 回补失败
                Cmd->>Cmd: 写入 stock_compensation_task(PENDING) + ERROR
            end
        end
        Cmd-->>Cmd: 返回 500 INTERNAL_ERROR
    else 落单成功
        OrderRepo-->>OrderDF: 已保存 Order（CREATED）
        OrderDF-->>Cmd: Order
        Note over Cmd: 继续 ④ 返回结果
    end
```

下一步：[④ 返回结果 →](#seq-4)

<a id="seq-4"></a>
#### 7.3.4 ④ 返回结果

```mermaid
sequenceDiagram
    participant Cmd as OrderCmdFacadeImpl
    participant Facade as OrderFacadeImpl
    participant Ctrl as OrderController
    actor Buyer as 买家调用方

    Cmd-->>Facade: Order(orderNo, buyerId, CREATED, amount, items)
    Facade->>Facade: 转 OrderResponse（只读本地快照）
    Facade-->>Ctrl: OrderResponse
    Ctrl-->>Buyer: 200 ApiResponse(data=orderNo/status/amount/items/createdAt)
    Note over Buyer,Ctrl: 后续订单详情只读 order_item 快照，不回查商品服务
```

返回 [① 入口与身份解析](#seq-1) ｜ [② SKU 查询与服务端计价](#seq-2) ｜ [③ 扣库存与落单](#seq-3)

### 7.4 发起支付与幂等三层防线

三层防线职责：

| 防线 | 解决的问题 | 落地做法 |
|---|---|---|
| 1. 查询复用未支付单 | 买家连点两次 `POST /api/payments` | 先按 `orderNo` 查支付单：`INIT` 直接返回同一 `paymentNo`；`SUCCESS`/`FAILED` 抛 `DUPLICATE_PAY(5103)`；订单 `PAID/CANCELLED` 由状态机返回 `INVALID_STATUS(5104)` |
| 2. 数据库唯一索引兜底 | 高并发两请求同时“查无记录” | `payment` 表 `uk_payment_order(order_no)` 保证最多一条；插入捕获 `DuplicateKeyException` 后重查按防线 1 语义返回复用或 409 |
| 3. 条件状态流转 | 重复/并发/矛盾回调 | `UPDATE payment ... WHERE status='INIT'` 影响行数 `==1` 后，同事务条件更新订单 `WHERE status='CREATED'`；终态矛盾时主动查询渠道终态再对账 |

`POST /api/payments` 只读取订单金额，不接受外部金额；`channel` 仅记录/忽略（模拟渠道），不得影响金额；支付单状态初始为 `INIT`，`idempotentKey = orderNo`。

### 7.5 支付回调、幂等与矛盾通知对账

`mock-success` 与内部回调共用 `PaymentCallbackCmdFacade.handle(paymentNo, notifiedStatus)`；每次回调先写 `payment_callback_log`。

```mermaid
sequenceDiagram
    actor Caller as 渠道/买家
    participant Ctrl as PaymentController
    participant Callback as PaymentCallbackCmdFacade
    participant PayRepo as PaymentRepository
    participant OrdRepo as OrderRepository

    Caller->>Ctrl: POST mock-success 或 /internal/payments/{paymentNo}/callback
    Ctrl->>Callback: handle(paymentNo, notifiedStatus)
    Callback->>PayRepo: 查询 payment 并写回调日志
    alt 支付单不存在
        Callback-->>Caller: 404 PAYMENT_NOT_FOUND(5101)
    else 支付单 INIT
        Note over Callback,OrdRepo: 同一本地事务
        Callback->>PayRepo: 条件更新 INIT -> notifiedStatus
        alt 通知 SUCCESS
            Callback->>OrdRepo: 条件更新 orders CREATED -> PAID
        end
        Callback-->>Caller: 200 PaymentResponse(终态)
    else 通知状态与本地终态一致
        Callback-->>Caller: 幂等返回当前状态
    else 通知状态与本地终态矛盾
        Note over Callback: 进入 7.5.1 主动查询对账
    end
```

<a id="seq-callback"></a>
#### 7.5.1 矛盾通知主动查询

```mermaid
sequenceDiagram
    participant Callback as PaymentCallbackCmdFacade
    participant ChannelA as PaymentChannelAbility
    participant PayRepo as PaymentRepository
    participant OrdRepo as OrderRepository

    Callback->>ChannelA: query(paymentNo)（本地事务外）
    alt 查询 SUCCESS
        alt 本地 FAILED
            Callback->>PayRepo: 条件更新 FAILED -> SUCCESS（对账修正）
            Callback->>OrdRepo: 条件更新 orders CREATED -> PAID
        else 本地 SUCCESS
            Note over Callback: 保持 SUCCESS
        end
        Callback-->>Callback: 写 RECONCILED 日志，返回 200
    else 查询 FAILED
        alt 本地 FAILED
            Note over Callback: 保持 FAILED
        else 本地 SUCCESS
            Callback-->>Callback: 不回退订单，写 ERROR 对账异常，返回 409
        end
    else 查询超时/不可用
        Callback-->>Callback: 保持本地状态，写 QUERY_FAILED，返回 503
    end
```

- 对账修正只允许 `FAILED -> SUCCESS`，且必须由主动查询确认；正常回调不执行该流转。
- `SUCCESS` 不自动回退，避免已支付订单被回滚；渠道返回 FAILED 与本地 SUCCESS 矛盾时记录异常并人工处理。
- 并发回调通过 `WHERE status = 期望值` 条件更新；影响行数为 0 时重查后幂等返回。

### 7.6 订单详情、分页与取消（选修）

- **订单详情**：按 `orderNo` 查询，不存在返回 `ORDER_NOT_FOUND(5001)` / 404；校验 `order.buyerId == currentBuyer().buyerId`，否则 403；明细直接读 `order_item` 快照，不调用商品服务。
- **订单分页**：只查当前买家；`status` 使用 `OrderStatus.from` 严格解析；`page/size` 边界校验；返回 `PageResult<OrderResponse>`，无数据返回空列表（`total=0`）。
- **支付查询**：按 `paymentNo` 查支付单，不存在 `PAYMENT_NOT_FOUND(5101)` / 404；通过 `orderNo` 查订单校验归属买家，否则 403。
- **取消订单（选修）**：仅本人且 `CREATED` 订单可取消；条件更新 `CREATED -> CANCELLED` 后，按订单明细调用 `restoreStock(orderNo, skuId, quantity)`；回补失败写补偿任务并返回 503，重复取消返回 409。该接口依赖商品侧回补能力，本轮可选实现。

### 7.7 部分失败补偿与重试

- 商品服务扣库存成功即提交；pay-service 本地事务只能回滚 `orders` / `order_item`，不能回滚远程库存。
- 多 SKU 扣减中途失败：逆序调用 `restoreStock(orderNo, skuId, quantity)` 回补已扣 SKU；单次回补失败写 `stock_compensation_task`（`REQUIRES_NEW`）并继续处理其余 SKU，返回原错误，不落单。
- 落单异常：本地事务回滚订单与明细后，逆序回补全部已扣 SKU；回补失败同样落补偿任务，接口返回 500。
- 定时任务按 `next_retry_at` 重试 `PENDING` 任务，使用同一 `orderNo` 作为 `bizNo`；商品侧幂等保证不会重复加库存，超过重试上限置 `FAILED` 并告警。
- `deduct` / `restore` 均带 `bizNo`，Feign 仍关闭自动重试；超时按失败处理，由补偿任务受控重试。

## 8. 跨服务调用与本地联调配置

### 8.1 Nacos + OpenFeign + Token 透传

- `pay-service-server` 保持默认 `local`：in-memory H2 + `spring.cloud.nacos.discovery.enabled=false`，可直接 `mvn -f pay-service/pom.xml clean test`。
- 保持 `application-nacos.yml`：开启 Nacos 发现、`server-addr: 127.0.0.1:8848`、group 与 user/product 统一为 `LZU_LOCAL`；`application-mysql.yml` 连接 `mall_trade` 并关闭 schema 初始化。
- 根 POM 与 `infrastructure` 模块补齐 MyBatis-Plus 3.5.7、MapStruct 1.6.3 + lombok-mapstruct-binding 0.2.0（annotationProcessorPaths 与 product-service 一致）；`server` 保持 `spring-boot-maven-plugin` 可执行 jar 打包。
- `infrastructure-port` 声明窄 Feign Proxy（`UserProxy`、`ProductProxy`、`PaymentChannelProxy`），直接映射内部接口并解析 `ApiResponse`；不依赖上游 `client` 二方包的 Facade 接口，`@EnableFeignClients(basePackages = "com.xingyun.training.pay.infrastructure.port.rpc")` 精确扫描。
- product-service 增加 `stock_change_log` 表，`deduct` 请求增加 `bizNo`，新增 `restore` 接口与并发/幂等测试；`server` 启动类加 `@EnableScheduling`，运行 `StockCompensationRetryJob`。
- `UserFeignConfiguration` 注册 `RequestInterceptor`：从 `RequestContextHolder` 读取当前 `HttpServletRequest` 的 `Authorization` Header，非空时写入 Feign `RequestTemplate.header("Authorization", value)`；异步/后台线程无请求上下文时不写，不得抛 NPE。
- OpenFeign 超时配置：默认连接超时可配置（如 2s），读取超时（如 3s）；扣库存接口关闭重试，查询接口也不默认盲目重试。

### 8.2 上游契约与异常映射

| 下游能力 | 上游接口 | 成功处理 | 失败映射 |
|---|---|---|---|
| 当前买家 `UserAbility.currentBuyer()`（新增） | `user-service` `GET /internal/buyers/current`（无参，透传 Bearer；新增只读内部接口） | 返回 `buyerId/accountId/name/status`；实时校验 `role = BUYER` 且账号、买家均启用 | 401 → `UNAUTHORIZED(401)`；403/角色非 BUYER/买家不存在或禁用 → `FORBIDDEN(403)`；503/超时/连接失败/无实例/非法响应 → `SERVICE_UNAVAILABLE(503)` |
| 查 SKU `ProductAbility.getSku(skuId)` | `product-service` `GET /internal/skus/{skuId}` | `id/productId/spec/price/stock/status/productStatus/available`，校验可售后参与计价 | 404/4201 → `PARAM_ERROR(400)`（SKU 不存在/已下架）；401 → 401；503/超时 → 503 |
| 取商品名（快照用） | `product-service` `GET /api/products/{id}` | 取 `name` 作为 `productName`；同一 `productId` 在单次下单内缓存复用；超过 128 字符返回 400 | 404 时降级为 `sku.spec`（不阻断可售 SKU 下单）；503 按下游不可用处理 |
| 扣库存 `ProductAbility.deductStock(bizNo, skuId, quantity)` | `product-service` `POST /internal/skus/{skuId}/deduct`（请求 `{bizNo, quantity}`） | 幂等日志 + 条件更新成功；重复 `bizNo` 返回成功 | 409/4202 → `STOCK_NOT_ENOUGH(5102)`；404/4201 → `PARAM_ERROR(400)`；重复但数量不一致 → 409；503/超时 → 503 |
| 回补库存 `ProductAbility.restoreStock(bizNo, skuId, quantity)` | `product-service` `POST /internal/skus/{skuId}/restore`（请求 `{bizNo, quantity}`） | 幂等日志 + `stock += quantity`；重复调用不重复加库存 | 404/4201 → `PARAM_ERROR(400)`；重复但数量不一致 → 409；503/超时 → 503 |
| 查询渠道终态 `PaymentChannelAbility.query(paymentNo)` | 模拟渠道查询（mock 实现按 `paymentNo` 返回配置终态） | 返回 `SUCCESS` / `FAILED`，用于矛盾回调对账 | 超时/不可用 → 503，保持本地状态并记录 `QUERY_FAILED` |

- 内部 SKU 接口同样受商品服务 `TokenInterceptor` 拦截（`/api/**` 与 `/internal/**`），因此所有 Feign 调用必须携带当前请求 Authorization；本地联调先登录 user-service 获取买家 Token，再调用 pay-service。
- Token 身份：`userId` / `sub` 都是 `accountId`，不能当 `buyerId`；统一用 `currentBuyer().buyerId` 做归属校验，`SELLER` 调用写接口返回 403；`JwtTokenService` 保持现有解析。
- 跨服务改动：user-service 新增当前买家接口；product-service 增加 `stock_change_log`、`deduct` 的 `bizNo` 幂等参数与幂等 `restore` 接口。两者均需评审确认并单独回归。
- Token 密钥与 user-service 保持一致（`app.jwt.secret` 默认值一致），`TokenInterceptor` 解析失败/过期/缺失统一 401，`afterCompletion` 清理 `UserContext` ThreadLocal。

### 8.3 本地启动与接口文档

- 默认本地：`mvn -f pay-service/pom.xml -DskipTests clean package` 后启动 `pay-service-server`（8083，H2 内存库，Nacos 发现关闭）。
- 三方联调：Docker 启动 Nacos 2.2.3；user-service（`local` H2 + 按 `tools/README.md` 开启 Nacos 注册，8081）、product-service（`nacos` profile，8082）、pay-service（`nacos` profile，8083）注册到同一 group `LZU_LOCAL`。
- Swagger：`http://127.0.0.1:8083/swagger-ui.html`；OpenAPI：`http://127.0.0.1:8083/v3/api-docs`，配置 `OpenApiConfig` Bearer JWT 鉴权方案与中文 `@Tag`/`@Operation`，供 Apifox 导入调试。

## 9. 测试方案与验收

### 9.1 AAA 四层测试

| 层级 | 测试类/内容 | 断言重点 |
|---|---|---|
| 枚举/值对象 | `OrderStatusTest`、`PaymentStatusTest`（common 层） | 合法枚举值解析、非法/空值抛 `PARAM_ERROR`，不静默 fallback |
| Converter | `OrderRequestConverterTest`、`OrderVOConverterTest`、`PaymentConverterTest`、`OrderPOConverterTest`、`PaymentPOConverterTest` | Domain ↔ PO ↔ VO 字段完整、`items` 快照映射、金额单位分、空值边界 |
| DomainService | `OrderDomainServiceTest`、`PaymentDomainServiceTest`（纯 JUnit 5，无 Mock/Spring/DB） | 计价与溢出、数量非法、快照字段、`assertCanPay`/`assertCanMockSuccess`、全部合法/非法状态组合 |
| Mockito 编排 | `OrderCmdFacadeImplTest`、`PaymentCmdFacadeImplTest`、`PaymentCallbackCmdFacadeTest` | 买家禁用 403（不查 SKU、不扣库存）、库存不足 409、多 SKU 部分扣减失败逆序回补、回补失败落补偿任务、落单异常回补、重复支付复用、回调幂等/矛盾查询/对账、下游 503 映射 |
| 跨服务（user-service） | `InternalBuyerControllerTest` / `BuyerCurrentIntegrationTest` | `GET /internal/buyers/current` 缺 Token 401、角色非 BUYER 403、账号/买家禁用 403、正常返回 buyerId；透传原 Bearer |
| 跨服务（product-service） | `StockChangeIdempotencyTest` / `StockRestoreIntegrationTest` | 同一 `bizNo + skuId` 重复 `deduct` 只扣一次、重复 `restore` 只加一次；数量不一致 409；并发重复请求只生效一次 |
| 补偿任务 | `StockCompensationRetryJobTest` / `StockCompensationTaskRepositoryImplTest` | 回补失败落 `PENDING`；定时任务用同一 `bizNo` 重试；成功置 `SUCCESS`，超过上限置 `FAILED` |
| Repository | `OrderRepositoryImplTest`、`PaymentRepositoryImplTest`（JUnit + H2） | 订单+明细事务原子性、快照读取、条件更新影响行数、唯一索引、分页与状态过滤 |
| 集成 | `@SpringBootTest` + H2：`OrderCreateIntegrationTest`、`PaymentIdempotencyIntegrationTest`、`OrderHttpValidationIntegrationTest`、`FeignTokenPropagationTest` 等 | 真实 HTTP 状态码/业务码、JSON 拒绝小数/未知字段、缺失 Token 401、跨服务 Feign 透传 Header（可用 MockWebServer/WireMock 或本地联调验证） |

### 9.2 六大必测场景与预期

| # | 场景 | 预期结果（HTTP / ErrorCode / 数据验证） |
|---|---|---|
| 1 | 多 SKU 服务端计价 + 改价快照 | 订单 `amount = Σ(price * qty)`，明细小计正确；商品改价/改名/下架后订单详情快照不变；请求额外金额字段被忽略 |
| 2 | 买家禁用下单 | 返回 403 `FORBIDDEN`；`ProductAbility.deductStock` 与 `OrderRepository.save` 均 `never()`，库存不变 |
| 3 | 库存不足下单 | 返回 409 `STOCK_NOT_ENOUGH(5102)`；`orders` / `order_item` 无新增；多 SKU 场景已扣 SKU 逆序回补，回补失败落补偿任务 |
| 4 | 重复发起支付 + 重复/矛盾回调 | 两次 `POST /api/payments` 返回同一 `paymentNo`，仅一条 `payment`；重复成功回调幂等；成功/失败矛盾回调触发主动查询，按平台终态收敛 |
| 5 | 状态机非法流转 | 已 `PAID`/`CANCELLED` 订单再支付/取消返回 409 `INVALID_STATUS(5104)`；订单 `CREATED` 但已有 `SUCCESS`/`FAILED` 支付单再发起支付返回 409 `DUPLICATE_PAY(5103)`；`FAILED` 支付单正常回调成功时进入对账，不直接翻转；原状态与数据不变 |
| 6 | 扣库存成功但落单异常 | 本地 `orders` / `order_item` 原子回滚；逆序调用 `restore` 回补全部已扣 SKU；回补失败落补偿任务；接口返回 500；`verify(orderRepository, never()).save(any())` 等无脏数据断言通过 |

补充测试：

- 无 Token / 非法 Token 访问任意 `/api/**` 返回 401；`SELLER` Token 访问下单/支付返回 403；非本人订单/支付查询与操作返回 403。
- `GET /internal/buyers/current`：缺 Token 401、非 BUYER 403、账号或买家禁用 403、正常返回 buyerId；Feign 透传原 `Authorization`。
- 回调对账：成功→失败矛盾回调查询返回 SUCCESS 时保持 SUCCESS/PAID；失败→成功矛盾回调查询返回 SUCCESS 时 `FAILED -> SUCCESS` 并转 PAID；查询返回 FAILED 且本地 SUCCESS 时不回退订单、返回 409 并记录对账异常；查询超时返回 503、状态不变。
- 库存幂等：同一 `bizNo + skuId` 重复 `deduct` 只扣一次、重复 `restore` 只加一次；数量不一致返回 409；并发重复调用最终只生效一次；补偿任务重试使用同一 `bizNo`。
- 分页 `status` 非法值、`page/size` 越界、`quantity <= 0`、`items=[]`、`items=[null]`、重复 `skuId`、小数数量、非法 JSON 均返回 400，不产生写入；商品名超过 128 字符返回 400。
- 并发：多线程同时 `POST /api/payments` 同一订单，数据库仅 1 条支付单且返回同一 `paymentNo`（或按矩阵 409）；并发 `mock-success` 最终只有一次有效状态流转。
- Feign：下游无实例/超时返回 503；下游 401 保持 401；下游扣库存 `4202` 正确映射 `5102`；`RequestInterceptor` 透传 `Authorization` 且无请求上下文不抛异常。
- 验收命令：`mvn -f pay-service/pom.xml clean test` 全绿；本地三方联调完成完整交易闭环并能通过 Swagger/Apifox 复现。

## 10. 风险与待评审决策

| 风险/决策 | 说明 | 建议 |
|---|---|---|
| 当前买家 `buyerId` 来源（跨服务） | 基线 Token 的 `userId` / `sub` 等于 `accountId`，不是 `buyerId` | 在 user-service 新增只读 `GET /internal/buyers/current`（待评审确认），pay-service 用 `currentBuyer()` 解析；若评审不允许，则需另行确认身份来源，不能猜 `buyerId` |
| 商品服务改造范围（跨服务） | 需要新增 `stock_change_log`、`deduct` 的 `bizNo` 参数与幂等 `restore` 接口 | 评审确认后单独提交、单独回归；用唯一索引保证扣减/回补幂等，避免重复变更库存 |
| 回调矛盾与渠道查询 | 成功/失败回调乱序或伪造时，本地终态可能与平台不一致 | 矛盾通知主动查询渠道终态；`FAILED -> SUCCESS` 仅对账修正；本地 `SUCCESS` 不自动回退，记录异常人工处理 |
| 补偿任务可靠性 | 回补失败只落库还不够，需要定时重试与告警 | `stock_compensation_task` + `@Scheduled` 重试，同一 `orderNo` 重试依赖商品侧幂等；超过上限置 `FAILED` 告警 |
| 商品名快照来源 | 内部 `SkuResponse` 不含商品标题，需要额外调用 `GET /api/products/{id}` | 单次下单按 `productId` 缓存详情；只存 `name`，404 时降级为 `sku.spec`，超过 128 字符返回 400 |
| MySQL 并发行为 | H2 仅验证基础 SQL/事务语义，MySQL 下条件更新与唯一索引并发行为需真实环境复测 | W4 联调时在 MySQL 复测扣库存/支付并发；测试不依赖 H2 与 MySQL 差异实现 |
| 超时/重试 | 扣库存/回补接口均带 `bizNo` 幂等，但仍不宜盲目自动重试 | Feign 关闭自动重试；超时按失败处理，由补偿任务受控重试，避免长事务和重复扣减 |
| 选修范围 | 取消订单、支付回调验签、超时关单为选修 | 本轮优先必修与六大场景；取消订单在回补接口落地后可选实现 |
