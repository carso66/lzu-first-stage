# 【技术方案】第一阶段训练 · 支付服务（W3 支付域与交易闭环）V1.0

> 作者：任宇航　｜　日期：2026-12-23　｜　基线：`upstream/320250945481` @ `598cf6d`（已合并 PR #83）　｜　对齐文档：支付服务 PRD V1.1、W3 支付域与交易闭环课件、支付域业务速查、DDD 与工程规范

## 0. 上游基线与评审前置结论

开工前核对 `upstream` 分支，结果如下：

| 分支 | 最新提交 | 提交时间 | 与本地基线关系 | 结论 |
|---|---|---|---|---|
| `main` | `312c387` | 2026-12-07 | 旧于 `320250945481` | 无非学号分支新提交 |
| `feat/user-service-deploy` | `36d23a6` | 2026-12-11 | 无变化 | 无新提交 |
| `feat/product_demo` | `afa55ea` | 2026-12-16 | 领先于 `main`，尚未合入 `320250945481` / `main` | **最新非学号分支更新**，含登录身份字段调整 |
| `320250945481`（学号基线分支，非本次问题的“非学号分支”） | `598cf6d` | 2026-12-21 | 已合入 PR #83（W2 整改） | W3 从该基线拉分支 |

`feat/product_demo` 最新提交为 `fix(product): 修正卖家身份解析并补充发布身份校验`，核心变化：

- `user-service` 登录响应与 JWT 将 `userId` 调整语义为 `identityId`：`BUYER` 身份取 `buyer.id`，`SELLER` 身份取 `seller.id`，不再等于 `account.id`。
- `product-service`、`pay-service` 的 `LoginUser` 与 JWT 解析字段同步为 `identityId`，角色改为枚举 `UserTypeEnum`。
- `product-service` 发布商品增加“仅 `SELLER` 身份可发布”校验。

该分支目前只是非学号演示分支，未并入 W3 基线 `320250945481`；但 W3 下单必须拿到当前买家的 `buyerId`，而基线 `320250945481` 的登录 Token 中 `userId = accountId`（账号表与买家表各自自增，`accountId` 不一定等于 `buyerId`）。本方案决策如下：

1. **基线以 `320250945481@598cf6d` 为准**，不整体合并 `feat/product_demo`（避免覆盖已合入的 W1/W2 实现）。
2. **最小同步身份契约**：从 `feat/product_demo` 只移植与身份解析相关的最小改动：user-service 登录按角色查询 `buyer.id` / `seller.id` 写入 `identityId`；pay-service 解析 `identityId`（兼容旧 Token 的 `userId` claim），下单只接受 `role = BUYER` 且 `identityId` 作为 `buyerId`。该跨项目同步需在 S1 评审确认；若评审要求严格只改 `pay-service`，则退化为“本地验收数据保证 Token 中 `userId` 即 `buyerId`”的兼容实现，并在风险清单中保留该问题。
3. **库存回补接口前置确认**：当前 W2 主干商品服务仅有 `GET /internal/skus/{skuId}` 与 `POST /internal/skus/{skuId}/deduct`，**没有回补库存接口**。本方案下单失败补偿与取消订单回补需要商品服务增加最小内部接口（详见 7.7）；若本周不允许改动商品服务，必修验收按 PRD 允许的“明确 ERROR 补偿告警日志”兜底并记录人工对账信息，取消订单选修不做。

## 1. 文档说明

- 涉及项目：`pay-service`（支付域，端口 `8083`，数据库 `mall_trade`），跨服务依赖 `user-service`（`8081`）与 `product-service`（`8082`）。
- 本文覆盖 W3 的**多 SKU 下单（服务端计价 + 商品快照 + 扣库存）、订单详情/分页、发起支付、支付查询、mock 支付成功回调、订单/支付双状态机、支付幂等三层防线、跨服务部分失败补偿**，以及对应的分层、表结构、配置和测试方案。
- 以当前已提交骨架（`pay-service` 七模块、`Order`/`OrderItem`/`Payment`、`OrderStatus`/`PaymentStatus`、`OrderFacade`/`PaymentFacade`、`schema.sql`）为基础增量补齐，不改变对外路径与契约字段。
- 阅读对象：导师评审（S1 需求与方案、S2 时序与测试用例、S3 代码走查）与本人实现。

## 2. 术语

| 术语 | 说明 |
|---|---|
| Order（订单） | 买家一次购买行为的交易主记录，含订单号、买家 ID、状态、总金额（`Long` 分）与时间 |
| OrderItem（订单明细） | 订单内单个 SKU 购买条目，保存下单瞬间商品名、成交单价、数量与金额小计快照 |
| Payment（支付单） | 针对一笔待支付订单发起的模拟支付记录，一笔订单最多一条支付单 |
| 商品快照 | 下单瞬间固化的 `productName`、`price`；后续改价/改名/下架不影响历史订单 |
| 幂等 | 重复点击或重复回调时最终业务状态一致，不重复建单、不重复扣款、不重复改状态 |
| 服务端计价 | 订单金额只由服务端按实时 SKU 单价 × 数量求和，请求不接收也不信任任何前端金额 |
| 跨服务补偿 | 远程扣库存已提交而本地落单失败时，主动回补库存或输出明确告警，避免账实不一致 |

## 3. 需求与范围

依据 [PRD](PRD.md) 与 [W3 课件](../../course/weeks/W3-支付域与交易闭环.md)：

- **做**：多 SKU 下单（买家启用校验、SKU 上架/库存校验、服务端计价、快照、扣库存）；订单详情与买家分页；发起支付（复用 `INIT` 单、唯一索引兜底）；支付查询；`mock-success` 幂等回调并联动订单转 `PAID`；订单/支付双状态机；落单失败的补偿/告警；取消未支付订单（选修）。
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
| `POST` | `/api/orders/{orderNo}/cancel` | 取消未支付订单 + 回补库存（选修） | 401 / 403 / 404 / 409 / 503 |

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
| 503 | SERVICE_UNAVAILABLE | 下游 user/product 服务无实例、超时、连接失败或不可用 | 503 |
| 5001 | ORDER_NOT_FOUND | 订单不存在 | 404 |
| 5101 | PAYMENT_NOT_FOUND | 支付单不存在 | 404 |
| 5102 | STOCK_NOT_ENOUGH | 库存不足（商品侧 4202 映射） | 409 |
| 5103 | DUPLICATE_PAY | 重复支付（订单已支付/支付单已成功） | 409 |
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
        INIT --> SUCCESS: mock-success 回调成功
        INIT --> FAILED: 支付失败
        SUCCESS --> [*]
        FAILED --> [*]
    }
```

### 4.3 静态 DomainService 纯函数

`OrderDomainService` / `PaymentDomainService` 放在 `domain/service`，零 Spring、零 MyBatis、零仓储依赖，便于纯 JUnit 5 单测：

```java
public static void assertCanPay(Order order) {
    if (order.getStatus() == OrderStatus.PAID) {
        throw new BizException(ErrorCode.DUPLICATE_PAY, "订单已支付，不能重复发起支付");
    }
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

状态/错误码矩阵（所有非法流转保持原状态不变并返回 409）：

| 操作 | 当前状态 | 结果 |
|---|---|---|
| 发起支付 `POST /api/payments` | 订单 `CREATED` 且无支付单 | 创建 `INIT` 支付单，返回 `paymentNo` |
| 发起支付 | 订单 `CREATED` 且已有 `INIT` 支付单 | 幂等复用，返回同一 `paymentNo` |
| 发起支付 | 订单 `CREATED` 且已有 `SUCCESS` 支付单 | `DUPLICATE_PAY(5103)` / 409 |
| 发起支付 | 订单 `CREATED` 且已有 `FAILED` 支付单 | `INVALID_STATUS(5104)` / 409（唯一索引保证不能新建第二条） |
| 发起支付 | 订单 `PAID` | `DUPLICATE_PAY(5103)` / 409 |
| 发起支付 | 订单 `CANCELLED` | `INVALID_STATUS(5104)` / 409 |
| `mock-success` | 支付单 `INIT` + 订单 `CREATED` | 支付单 `SUCCESS`，订单同步 `PAID` |
| `mock-success` | 支付单 `SUCCESS` | 幂等返回成功，不重复更新 |
| `mock-success` | 支付单 `FAILED` | `INVALID_STATUS(5104)` / 409 |
| `mock-success` | 支付单 `INIT` 但订单非 `CREATED` | `INVALID_STATUS(5104)` / 409，事务回滚 |
| 取消订单（选修） | 订单 `CREATED` | 订单 `CANCELLED` + 回补库存 |
| 取消订单（选修） | 订单 `PAID` / `CANCELLED` | `INVALID_STATUS(5104)` / 409 |

### 4.4 服务端计价与商品快照

- `CreateOrderRequest` 只接收 `items[{skuId, quantity}]`，**不接收任何金额字段**；即使调用方额外传入 `amount`/`price` 也被忽略且不参与计算。
- 下单时按 `skuId` 去重合并数量（同一 SKU 多行合并为一行，数量相加并检查溢出），避免重复行导致重复扣减与快照歧义。
- 对每个 SKU 调用商品服务内部查询获取 `price`、`productStatus`、`status`、`stock`、`available`：
  - `productStatus != ON` 或 `status != 1` 或 `available != true` 或 `stock < quantity` 均为不可售；不存在/不可售按业务规则拒绝，库存不足返回 `STOCK_NOT_ENOUGH(5102)` / 409。
- `itemAmount = price * quantity`，`orderAmount = Σ itemAmount`；将 `productName`、`price`、`quantity`、`amount` 写入 `OrderItem` 快照。`productName` 由商品标题与规格拼装（`ProductAbility` 通过 `ProductFacade.detail(productId)` 获取商品名，取不到时可退化为规格描述，具体在 8.2 说明）。后续商品改价、改名或下架，订单详情只读快照，不回查商品服务最新数据。
- 订单号/支付单号由服务端生成（如 `ORD`/`PAY` + 时间戳 + 随机段），数据库唯一索引兜底碰撞；`idempotentKey` 固定为对应 `orderNo`（用于审计与排查，支付防重主约束仍是 `uk_payment_order(order_no)`）。

## 5. 分层结构与关键类

沿用骨架七模块，按 DDD 与 W2 已落地风格补齐：

```text
pay-service
├── pay-service-common        ErrorCode/BizException/ApiResponse/PageResult/OrderStatus/PaymentStatus/LoginUser
├── pay-service-client        OrderFacade/PaymentFacade + Request/Response（对外契约，保持字段与路径）
├── pay-service-domain        零 Spring/零 MyBatis：model(order,payment,BaseEntity) + service(静态规则) + repository 接口 + ability 端口 + valueobject
├── pay-service-application   controller + domain.request/response VO + converter(静态 INSTANCE) + facade/impl + facade/cmd + facade/query + facade/domain + config + security
├── pay-service-infrastructure MyBatis-Plus：PO/Mapper/POConverter/RepositoryImpl + JwtTokenService
├── pay-service-infrastructure-port UserProxy/UserAbilityImpl、ProductProxy/ProductAbilityImpl、Feign RequestInterceptor、OpenFeign 配置
└── pay-service-server        启动类(@EnableFeignClients) + application*.yml + schema.sql + OpenAPI 配置
```

| 层 | 关键类 | 职责 |
|---|---|---|
| Controller | `OrderController` / `PaymentController` | 仅接收 `RequestVO`、`@Valid` 校验、调用 Facade、`ResponseVO` 输出；不直接复用 client `Request/Response` 作为 HTTP 出入参 |
| Facade | `OrderFacadeImpl` / `PaymentFacadeImpl`（仅 `@Service`） | 实现 client 契约接口，做参数/响应包装与门面编排，**不再挂 `@RestController`** |
| CmdFacade | `OrderCmdFacadeImpl` / `PaymentCmdFacadeImpl` | 写用例编排：远程能力调用、补偿、本地事务边界、幂等与条件更新；`save`/`mockSuccess` 在本地事务内 |
| QueryFacade | `OrderQueryFacadeImpl` / `PaymentQueryFacadeImpl` | 订单详情（含快照）、买家分页（状态/分页校验）、支付单查询与归属校验 |
| DomainFacade | `OrderDomainFacadeImpl` / `PaymentDomainFacadeImpl` | 每门面只操作一个聚合：仓储解包、状态机调用、条件流转、持久化；必要时暴露事务方法 |
| DomainService | `OrderDomainService` / `PaymentDomainService` | 纯静态：计价、快照构建、数量校验、状态流转与幂等键规则 |
| Converter | `OrderRequestConverter` / `OrderVOConverter` / `PaymentRequestConverter` / `PaymentVOConverter` / `OrderPOConverter` / `PaymentPOConverter` | MapStruct `@Mapper(builder = @Builder(disableBuilder = true))` + `INSTANCE = Mappers.getMapper(...)`；禁止 Spring 注入、手写替代转换器 |
| Repository | `OrderRepositoryImpl` / `PaymentRepositoryImpl` | 单表 Mapper 读写；订单主+明细同事务插入与组装查询；条件状态更新返回影响行数；分页查询用 MyBatis-Plus 分页插件 |
| Ability | `UserAbility` / `UserAbilityImpl`、`ProductAbility` / `ProductAbilityImpl` | 接口在 `domain/ability`，实现与 Feign Proxy 在 `infrastructure-port`；领域/应用不直接依赖 Feign/HTTP |
| Security/Config | `TokenInterceptor` / `UserContext` / `GlobalExceptionHandler` / `WebMvcConfig` / `OpenApiConfig` / `UserFeignConfiguration` | Token 解析与清理、异常映射、Swagger Bearer 安全配置、Feign Token 透传与超时 |

**分层红线**：

- `domain` 零 Spring/MyBatis；VO/Request/Domain/PO 不混用；Controller 不做业务逻辑，DomainFacade 不接收 Request/Response/VO/PO。
- 同层不互调；Controller 只调用 Facade；Cmd/Query 通过 DomainFacade/Ability 访问仓储与远程能力。
- 事务约定：`@Transactional` 只包本地 `mall_trade` 的写方法（`OrderDomainFacadeImpl.save`、`PaymentDomainFacadeImpl` 的状态流转），**不包任何 Feign 调用**。下单由非事务的 `OrderCmdFacadeImpl` 编排，落单调用独立事务 Bean（或 `TransactionTemplate`），禁止同类 `this.xxx()` 自调用绕过代理。

## 6. 表结构与持久化

`schema.sql` 保持现有表结构为主，字段全部沿用骨架约定（时间戳毫秒、金额 `BIGINT` 分、`version` 乐观字段）：

### orders

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键自增 |
| order_no | varchar(64) | 订单号，非空；唯一索引 `uk_orders_no` |
| buyer_id | bigint | 买家 ID（来自 Token `identityId`） |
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
| product_name | varchar(128) | 下单瞬间商品名快照 |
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

持久化要点：

- 修改订单/支付状态不得整对象覆盖写回；使用语义化条件更新：
  - `UPDATE payment SET status = 'SUCCESS', updated_at = ? WHERE payment_no = ? AND status = 'INIT'`
  - `UPDATE orders SET status = 'PAID', updated_at = ? WHERE order_no = ? AND status = 'CREATED'`
  - 取消：`UPDATE orders SET status = 'CANCELLED', updated_at = ? WHERE order_no = ? AND buyer_id = ? AND status = 'CREATED'`
- 条件更新返回 `int` 影响行数；影响行数 `0` 时重新查询区分“已被并发流转为终态（幂等/冲突）”与“记录不存在”，不得静默当作成功。
- `OrderDomainFacadeImpl.save(order)` 在单个本地事务内插入 `orders` 与全部 `order_item`，任一明细插入失败整单回滚，禁止残留半截订单。
- 订单分页按 `created_at DESC, id DESC` 稳定排序；`status` 非法值返回 400，`page >= 1`、`1 <= size <= 100`，越界返回 400。
- H2（`MODE=MySQL`）与 MySQL 下条件更新/唯一索引行为需一致；`schema.sql` 保留每次启动重建的简化方式，MySQL 环境通过 `application-mysql.yml` 关闭初始化脚本。

## 7. 核心流程

### 7.1 下单业务流程图

```mermaid
flowchart TD
    A["POST /api/orders（Bearer Token + items）"] --> B{"Token 有效？"}
    B -->|否| X401["401 UNAUTHORIZED"]
    B -->|是| C{"role = BUYER 且 identityId 非空？"}
    C -->|否| X403R["403 FORBIDDEN"]
    C -->|是| D["调用 user-service 查询买家"]
    D -->|买家不存在 / status != 1| X403["403 FORBIDDEN，不扣库存"]
    D -->|下游不可用 / 超时| X503["503 SERVICE_UNAVAILABLE"]
    D -->|买家启用| E{"items 非空、元素非空、quantity>=1、去重合并通过？"}
    E -->|否| X400["400 PARAM_ERROR"]
    E -->|是| F["逐个查询内部 SKU 与商品信息"]
    F -->|SKU 不存在 / 非 ON / 禁用| X400S["400 PARAM_ERROR 或 409，不扣库存、不落单"]
    F -->|库存不足| X5102["409 STOCK_NOT_ENOUGH"]
    F -->|全部可售| G["服务端计价 Σ(price×qty) + 构建商品快照"]
    G --> H["逐个调用内部扣库存（条件更新）"]
    H -->|任一失败或下游不可用| H1["回补此前已扣库存；失败打 ERROR 告警；不落单"]
    H -->|全部成功| I["本地事务写 orders + order_item"]
    I -->|落单异常| I1["本地事务回滚 + 补偿回补库存（或 ERROR 告警）；返回 500"]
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
    D -->|PAID| X5103A["409 DUPLICATE_PAY(5103)"]
    D -->|CANCELLED| X5104A["409 INVALID_STATUS(5104)"]
    D -->|CREATED| E{"按 orderNo 查询已有支付单"}
    E -->|INIT| R1["复用并返回原 paymentNo"]
    E -->|SUCCESS| X5103["409 DUPLICATE_PAY(5103)"]
    E -->|FAILED| X5104B["409 INVALID_STATUS(5104)"]
    E -->|无记录| F["创建 Payment：amount=order.amount, status=INIT, idempotentKey=orderNo"]
    F --> G{"插入结果"}
    G -->|成功| R2["200 返回 paymentNo + INIT"]
    G -->|唯一索引冲突| H["重查 orderNo 对应支付单"]
    H -->|INIT| R1
    H -->|SUCCESS| X5103
    H -->|FAILED| X5104B
```

### 7.3 跨服务下单时序图（标注补偿边界）

```mermaid
sequenceDiagram
    actor Buyer as 买家调用方
    participant Ctrl as OrderController
    participant Facade as OrderFacadeImpl
    participant Cmd as OrderCmdFacadeImpl
    participant UserA as UserAbilityImpl
    participant UserP as UserProxy
    participant ProdA as ProductAbilityImpl
    participant ProdP as ProductProxy
    participant OrderDF as OrderDomainFacadeImpl
    participant OrderRepo as OrderRepository
    participant UserS as user-service(8081)
    participant ProdS as product-service(8082)

    Buyer->>Ctrl: POST /api/orders（Authorization + items）
    Ctrl->>Ctrl: @Valid RequestVO + 严格 JSON/类型校验
    Ctrl->>Facade: create(CreateOrderRequest)
    Facade->>Cmd: createOrder(loginUser.identityId, request)
    Cmd->>Cmd: 校验 role == BUYER，buyerId 非空
    Cmd->>UserA: getBuyer(buyerId)
    UserA->>UserP: GET /api/buyers/{buyerId}
    Note over UserP,UserS: RequestInterceptor 透传 Authorization Header
    UserP->>UserS: GET /api/buyers/{buyerId}
    alt 买家不存在或禁用（status != 1）
        UserS-->>UserP: 404 / status=0
        UserP-->>UserA: 转换为不可下单
        Cmd-->>Buyer: 403 FORBIDDEN，未调用扣库存
    else 下游不可用
        UserS-->>UserP: 超时 / 无实例 / 503
        UserP-->>UserA: BizException(SERVICE_UNAVAILABLE)
        Cmd-->>Buyer: 503 SERVICE_UNAVAILABLE
    else 买家启用
        loop 每个去重后的 SKU
            Cmd->>ProdA: getSku(skuId)
            ProdA->>ProdP: GET /internal/skus/{skuId}（透传 Authorization）
            ProdP->>ProdS: 查询实时 SKU
            ProdS-->>Cmd: SkuResponse(price/productStatus/status/stock/available)
            Cmd->>Cmd: 校验可售 + 服务端计算 itemAmount + 记录快照
        end
        Cmd->>Cmd: 累加 totalAmount（Long 分，溢出保护）
        loop 每个 SKU 依次扣库存
            Cmd->>ProdA: deductStock(skuId, quantity)
            ProdA->>ProdP: POST /internal/skus/{skuId}/deduct
            ProdP->>ProdS: 单条条件 UPDATE（ON + SKU启用 + 库存足够）
            alt 任一 SKU 扣减失败
                ProdS-->>ProdP: 409/4202 或 404/4201
                ProdP-->>Cmd: BizException
                Cmd->>Cmd: 对此前已扣成功 SKU 发起回补；失败打 ERROR 告警
                Cmd-->>Buyer: 409/400/503，orders/order_item 无写入
            end
        end
        Note over Cmd,OrderRepo: 补偿边界：商品库存已 COMMIT，本地 mall_trade 事务尚未开始
        Cmd->>OrderDF: save(order)（独立本地 @Transactional）
        OrderDF->>OrderRepo: 插入 orders + order_item 快照
        alt 本地落单异常
            OrderRepo-->>OrderDF: 异常，本地事务回滚
            OrderDF-->>Cmd: 异常向上抛出
            Note over Cmd,ProdA: 本地事务无法回滚远程已提交库存
            Cmd->>ProdA: compensateRestore(skuId, quantity, orderNo)
            alt 回补失败
                Cmd->>Cmd: ERROR 补偿告警日志（orderNo/skuId/qty）
            end
            Cmd-->>Buyer: 500 INTERNAL_ERROR
        else 落单成功
            OrderRepo-->>OrderDF: 已保存 Order（CREATED）
            OrderDF-->>Cmd: Order
            Cmd-->>Buyer: 200 OrderResponse（orderNo/amount/items 快照）
        end
    end
```

### 7.4 发起支付与幂等三层防线

三层防线职责：

| 防线 | 解决的问题 | 落地做法 |
|---|---|---|
| 1. 查询复用未支付单 | 买家连点两次 `POST /api/payments` | 先按 `orderNo` 查支付单：`INIT` 直接返回同一 `paymentNo`；`SUCCESS` 抛 `DUPLICATE_PAY(5103)`；`FAILED` 抛 `INVALID_STATUS(5104)`；订单 `PAID/CANCELLED` 先被状态机拦截 |
| 2. 数据库唯一索引兜底 | 高并发两请求同时“查无记录” | `payment` 表 `uk_payment_order(order_no)` 保证最多一条；插入捕获 `DuplicateKeyException` 后重查按防线 1 语义返回复用或 409 |
| 3. 条件状态流转 | 重复/并发 `mock-success` 回调 | `UPDATE payment ... WHERE status='INIT'` 影响行数 `==1` 后，同事务条件更新订单 `WHERE status='CREATED'`；影响行数异常则回滚 |

`POST /api/payments` 只读取订单金额，不接受外部金额；`channel` 仅记录/忽略（模拟渠道），不得影响金额；支付单状态初始为 `INIT`，`idempotentKey = orderNo`。

### 7.5 `mock-success` 幂等回调

```mermaid
sequenceDiagram
    actor Buyer as 买家
    participant Ctrl as PaymentController
    participant Cmd as PaymentCmdFacadeImpl
    participant PayDF as PaymentDomainFacadeImpl
    participant OrdDF as OrderDomainFacadeImpl
    participant PayRepo as PaymentRepository
    participant OrdRepo as OrderRepository

    Buyer->>Ctrl: POST /api/payments/{paymentNo}/mock-success
    Ctrl->>Cmd: mockSuccess(paymentNo, buyerId)
    Cmd->>PayDF: findByPaymentNo(paymentNo)
    alt 支付单不存在
        PayDF-->>Cmd: BizException(PAYMENT_NOT_FOUND)
        Cmd-->>Buyer: 404 5101
    else 支付单已 SUCCESS
        PayDF-->>Cmd: 直接幂等返回 PaymentResponse(SUCCESS)
        Cmd-->>Buyer: 200 成功，不重复写库
    else 支付单 FAILED
        Cmd-->>Buyer: 409 INVALID_STATUS(5104)
    else 支付单 INIT
        Cmd->>OrdDF: findByOrderNo(orderNo) + 归属校验 + OrderDomainService.assertCanPay
        alt 订单非 CREATED 或非本人
            Cmd-->>Buyer: 409 5104 或 403
        else 订单合法
            Note over Cmd,OrdRepo: 同一本地事务（仅 mall_trade）
            Cmd->>PayRepo: 条件更新 payment INIT -> SUCCESS
            alt 影响行数 == 0（并发已流转）
                Cmd->>PayRepo: 重查；SUCCESS 幂等返回，FAILED 冲突
            else 影响行数 == 1
                Cmd->>OrdRepo: 条件更新 orders CREATED -> PAID
                alt 影响行数 == 0
                    Cmd-->>Buyer: 抛 INVALID_STATUS，事务回滚支付单更新
                else 影响行数 == 1
                    Cmd-->>Buyer: 200 PaymentResponse(SUCCESS)
                end
            end
        end
    end
```

### 7.6 订单详情、分页与取消（选修）

- **订单详情**：按 `orderNo` 查询，不存在返回 `ORDER_NOT_FOUND(5001)` / 404；校验 `order.buyerId == 当前买家 identityId`，否则 403；明细直接读 `order_item` 快照，不调用商品服务。
- **订单分页**：只查当前买家；`status` 使用 `OrderStatus.from` 严格解析；`page/size` 边界校验；返回 `PageResult<OrderResponse>`，无数据返回空列表（`total=0`）。
- **支付查询**：按 `paymentNo` 查支付单，不存在 `PAYMENT_NOT_FOUND(5101)` / 404；通过 `orderNo` 查订单校验归属买家，否则 403。
- **取消订单（选修）**：仅本人且 `CREATED` 订单可取消；先用条件更新将订单从 `CREATED` 转 `CANCELLED`（幂等保护，重复取消返回 `INVALID_STATUS(5104)` / 409），再按订单明细调用商品侧回补库存。回补失败时输出 `ERROR` 告警并保留 `orderNo` 对账信息，接口返回 503 提示下游异常；本节依赖 7.7 中的商品侧回补接口，若本周不扩展商品服务则取消不交付。

### 7.7 部分失败补偿边界与回补接口

- **为什么本地 `@Transactional` 不能回滚远程库存**：`product-service` 扣库存 HTTP 成功后，其 `mall_product` 事务已经 `COMMIT`；`pay-service` 本地 `orders` 落单失败只能回滚 `mall_trade`，远端库存不会自动恢复。
- **多 SKU 部分扣减失败**：对 SKU 依次扣减，任一 SKU 失败时对**此前已成功扣减的 SKU**逐一调用回补；补偿本身失败只能记 `ERROR` 日志（含 `orderNo`、`skuId`、`quantity`），并继续向上返回原始错误，不得吞异常。
- **落单异常补偿**：`OrderCmdFacadeImpl` 捕获 `orderDomainFacade.save(order)` 抛出的任意异常，记录 `ERROR` 告警日志后尝试同步回补全部已扣 SKU；本地事务保证 `orders` / `order_item` 原子回滚，接口返回 500。`OrderCmdFacadeImplTest` 必须验证该路径且断言 `verify(orderRepository, never()).save(any())` 等无脏数据写入。
- **商品侧回补接口建议（需 S1 确认是否允许在商品服务做最小增量）**：
  - `POST /internal/skus/{skuId}/restore`，请求 `{ "quantity": 1, "bizNo": "ORD..." }`；
  - 仅允许数量 `>= 1`，按 `(bizNo, skuId)` 幂等防止重复回补；库存回补条件更新 `stock = stock + quantity`，不校验商品上下架/SKU 启停（历史订单取消/失败补偿即使已下架也应归还库存）；
  - 失败返回对应业务错误码，pay-service 侧转换并按补偿策略记 `ERROR`；
  - 若评审不允许改商品服务：必修验收以“同步调用 + `ERROR` 补偿告警日志（记录订单号/SKU/数量）+ 不残留本地订单”满足 PRD 的“主动退还或明确告警”要求，取消订单选修同步关闭。
- **禁止自动重试扣库存**：`POST /internal/skus/{skuId}/deduct` 不是幂等接口，Feign 不得开启自动重试；下游超时结果未知时按失败处理并记录告警，避免重复扣减。

## 8. 跨服务调用与本地联调配置

### 8.1 Nacos + OpenFeign + Token 透传

- `pay-service-server` 保持默认 `local`：in-memory H2 + `spring.cloud.nacos.discovery.enabled=false`，可直接 `mvn -f pay-service/pom.xml clean test`。
- 新增/保持 `application-nacos.yml`：开启 Nacos 发现、`server-addr: 127.0.0.1:8848`、group 与 user/product 统一为 `LZU_LOCAL`；`application-mysql.yml` 连接 `mall_trade` 并关闭 schema 初始化。README 补充 Docker Nacos 2.2.3 + H2 本地联调与 `/v3/api-docs` / Swagger UI 导入 Apifox 的步骤。
- `pay-service-server` POM 补齐 MyBatis-Plus 3.5.7、MapStruct 1.6.3 + lombok-mapstruct-binding 0.2.0（编译插件 annotationProcessorPaths 配置与 product-service 一致）、`spring-boot-maven-plugin` 保持可执行 jar 打包。
- `@EnableFeignClients(basePackages = {"com.xingyun.training.user.client.facade", "com.xingyun.training.product.client.facade"})`，在 `infrastructure-port` 引入 `user-service-client` 与 `product-service-client` 依赖（不污染 domain）。
- `UserFeignConfiguration` 注册 `RequestInterceptor`：从 `RequestContextHolder` 读取当前 `HttpServletRequest` 的 `Authorization` Header，非空时写入 Feign `RequestTemplate.header("Authorization", value)`；异步/后台线程无请求上下文时不写，不得抛 NPE。
- OpenFeign 超时配置：默认连接超时可配置（如 2s），读取超时（如 3s）；扣库存接口关闭重试，查询接口也不默认盲目重试。

### 8.2 上游契约与异常映射

| 下游能力 | 上游接口 | 成功处理 | 失败映射 |
|---|---|---|---|
| 查买家 `UserAbility.getBuyer(buyerId)` | `user-service` `GET /api/buyers/{buyerId}`（`BuyerFacade.detail`，需 Bearer Token） | `BuyerResponse` 取 `buyerId/accountId/name/phone/status`；`status == 1` 视为启用 | 404 或 `status != 1` → `FORBIDDEN(403)`；401 → `UNAUTHORIZED(401)`；403 → `FORBIDDEN(403)`；503/超时/连接失败/无实例 → `SERVICE_UNAVAILABLE(503)` |
| 查 SKU `ProductAbility.getSku(skuId)` | `product-service` `GET /internal/skus/{skuId}`（`ProductFacade.getSku`） | `id/productId/spec/price/stock/status/productStatus/available`，校验可售后参与计价 | 404/4201 → `PARAM_ERROR(400)`（SKU 不存在/已下架）；401 → 401；503/超时 → 503 |
| 取商品名（快照用） | `product-service` `GET /api/products/{id}`（`ProductFacade.detail`） | `name` 与 `sku.spec` 拼装 `productName`；同一 `productId` 可在单次下单内缓存复用 | 404 时降级为 `sku.spec`（不阻断可售 SKU 下单）；503 按下游不可用处理 |
| 扣库存 `ProductAbility.deductStock(skuId, quantity)` | `product-service` `POST /internal/skus/{skuId}/deduct`（请求 `{quantity}`，成功 `data=true`） | 条件更新成功，继续流程 | 409/4202 → `STOCK_NOT_ENOUGH(5102)`；404/4201 → `PARAM_ERROR(400)`；401 → 401；503/超时 → 503；**禁止重试** |
| 回补库存（若接口确认） | `product-service` `POST /internal/skus/{skuId}/restore` | 幂等回补成功 | 失败仅用于补偿告警，不影响主错误返回；记录 ERROR |

- 内部 SKU 接口同样受商品服务 `TokenInterceptor` 拦截（`/api/**` 与 `/internal/**`），因此所有 Feign 调用必须携带当前请求 Authorization；本地联调先登录 user-service 获取买家 Token，再调用 pay-service。
- Token 身份契约（重点）：基线 `320250945481` 的 user-service 登录 `userId` 实际等于 `accountId`；按 0 节决策，建议从 `feat/product_demo` 最小同步 `identityId` 解析（`BUYER -> buyerId`），`pay-service` `LoginUser` 字段改名 `identityId`，`JwtTokenService` 解析 `identityId` claim，并兼容读取旧 `userId` claim。下单/支付接口必须校验 `role = BUYER`，使用 `identityId` 作为 `buyerId` 和订单归属校验依据；`SELLER` Token 调用订单/支付写接口返回 403。
- Token 密钥与 user-service 保持一致（`app.jwt.secret` 默认值一致），`TokenInterceptor` 解析失败/过期/缺失统一 401，`afterCompletion` 清理 `UserContext` ThreadLocal；`TokenInterceptor` 不参与 `/api/**` 之外的 Swagger/健康检查。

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
| Mockito 编排 | `OrderCmdFacadeImplTest`、`PaymentCmdFacadeImplTest` | 买家禁用 403、库存不足 409、多 SKU 部分扣减失败回补且 `verify(orderRepository, never()).save(any())`、落单异常触发补偿/告警、重复支付复用、`mock-success` 幂等/冲突、下游 503 映射 |
| Repository | `OrderRepositoryImplTest`、`PaymentRepositoryImplTest`（JUnit + H2） | 订单+明细事务原子性、快照读取、条件更新影响行数、唯一索引、分页与状态过滤 |
| 集成 | `@SpringBootTest` + H2：`OrderCreateIntegrationTest`、`PaymentIdempotencyIntegrationTest`、`OrderHttpValidationIntegrationTest`、`FeignTokenPropagationTest` 等 | 真实 HTTP 状态码/业务码、JSON 拒绝小数/未知字段、缺失 Token 401、跨服务 Feign 透传 Header（可用 MockWebServer/WireMock 或本地联调验证） |

### 9.2 六大必测场景与预期

| # | 场景 | 预期结果（HTTP / ErrorCode / 数据验证） |
|---|---|---|
| 1 | 多 SKU 服务端计价 + 改价快照 | 订单 `amount = Σ(price * qty)`，明细小计正确；商品改价/改名/下架后订单详情快照不变；请求额外金额字段被忽略 |
| 2 | 买家禁用下单 | 返回 403 `FORBIDDEN`；`ProductAbility.deductStock` 与 `OrderRepository.save` 均 `never()`，库存不变 |
| 3 | 库存不足下单 | 返回 409 `STOCK_NOT_ENOUGH(5102)`；`orders` / `order_item` 无新增；多 SKU 场景已扣 SKU 被回补或记录 ERROR 补偿 |
| 4 | 重复发起支付 + 重复回调 | 两次 `POST /api/payments` 返回同一 `paymentNo`，仅一条 `payment`；两次 `mock-success` 均成功且状态只更新一次，订单最终 `PAID` |
| 5 | 状态机非法流转 | 已 `PAID`/`CANCELLED` 订单再支付/取消、`FAILED` 支付单调 `mock-success` 等返回 409（按矩阵 `5103`/`5104`）；原状态与数据不变 |
| 6 | 扣库存成功但落单异常 | 本地 `orders` / `order_item` 原子回滚；触发补偿方法调用或输出 `ERROR` 补偿告警日志；接口返回 500；`verify(orderRepository, never()).save(any())` 等无脏数据断言通过 |

补充测试：

- 无 Token / 非法 Token 访问任意 `/api/**` 返回 401；`SELLER` Token 访问下单/支付返回 403；非本人订单/支付查询与操作返回 403。
- 分页 `status` 非法值、`page/size` 越界、`quantity <= 0`、`items=[]`、`items=[null]`、小数数量、非法 JSON 均返回 400，不产生写入。
- 并发：多线程同时 `POST /api/payments` 同一订单，数据库仅 1 条支付单且返回同一 `paymentNo`（或按矩阵 409）；并发 `mock-success` 最终只有一次有效状态流转。
- Feign：下游无实例/超时返回 503；下游 401 保持 401；下游扣库存 `4202` 正确映射 `5102`；`RequestInterceptor` 透传 `Authorization` 且无请求上下文不抛异常。
- 验收命令：`mvn -f pay-service/pom.xml clean test` 全绿；本地三方联调完成完整交易闭环并能通过 Swagger/Apifox 复现。

## 10. 风险与待评审决策

| 风险/决策 | 说明 | 建议 |
|---|---|---|
| Token 身份字段与 `feat/product_demo` | 最新非学号分支已把 `userId` 改为 `identityId`，但未并入 `320250945481`；基线直接用 `userId` 可能拿错买家 ID | S1 确认是否最小同步 user-service 登录身份解析 + pay-service 解析 `identityId`（兼容旧 `userId`）；否则验收需固定测试数据并记录遗留 |
| 商品服务无回补接口 | 当前 W2 主干只有扣库存接口，落单补偿/取消回补缺少远端接口 | S1 确认是否允许在商品服务新增幂等 `restore` 内部接口；不允许则按 ERROR 告警 + 对账日志兜底，取消选修暂缓 |
| 商品名快照来源 | 内部 `SkuResponse` 不含商品标题，需要额外调用 `ProductFacade.detail(productId)` | 单次下单按 `productId` 缓存详情；详情失败可降级为 `sku.spec`，不阻断已可售 SKU 下单（评审确认口径） |
| MySQL 并发行为 | H2 仅验证基础 SQL/事务语义，MySQL 下条件更新与唯一索引并发行为需真实环境复测 | W4 联调时在 MySQL 复测扣库存/支付并发；测试不依赖 H2 与 MySQL 差异实现 |
| 超时/重试 | 扣库存非幂等，自动重试会重复扣减 | Feign 扣库存禁用重试，合理配置连接/读取超时，超时按失败处理并记录补偿告警 |
| 选修范围 | 取消订单、支付回调验签、超时关单为选修 | 必修与六大场景优先，时间允许再补取消与验签；取消依赖回补接口结论 |

## 11. 实施步骤与提交拆分

1. **S1（需求/方案冻结）**：确认 0 节的 Token 身份与回补接口两项前置决策；补双状态机图、下单/支付业务流程图；按本文拆出 VO/Controller/Facade/DomainFacade/DomainService/Repository/Proxy 类骨架与表字段核对。
2. **S2（核心链路与测试）**：补齐 MyBatis-Plus/MapStruct/OpenFeign/Nacos 依赖与配置；实现领域模型、静态 DomainService、PO/Mapper/RepositoryImpl；实现下单、订单查询/分页、支付幂等、`mock-success` 与补偿；完成 Mockito 故障注入与 H2 集成测试，本地三方联调验证 Token 透传与 503 语义。
3. **S3（提测与文档）**：`mvn -f pay-service/pom.xml clean test` 全绿；补齐 Swagger/Apifox 联调说明与 6 大场景验证记录；技术方案与实现按提交拆分（`docs(pay-service): 新增 W3 支付域技术方案` 独立提交，代码按功能拆分提交），提测演示后按评审意见修订并保持文档与代码一致。
