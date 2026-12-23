# 【技术方案】第一阶段训练 支付服务 V1.0

## 文档变更日志

| 日期 | 版本 | 改动人 | 内容 |
|---|---|---|---|
| 2026-12-22 | 1.0.0 | 李松岩 | 依据支付服务 PRD V1.1 编写 W3 评审稿，覆盖下单、查询、取消、模拟支付及库存补偿 |

## 1. 术语

| 术语 | 说明 |
|---|---|
| Order | 订单聚合根，记录购买人、金额、订单状态和库存回补进度 |
| OrderItem | 订单内的明细实体，保存 SKU、件数、商品名称、成交单价和小计 |
| Payment | 支付单聚合根，一笔订单最多对应一笔支付单 |
| 商品快照 | 下单时写入明细的商品名称和成交单价，后续查询只读本地记录 |
| 支付幂等 | 重复发起时复用初始化支付单，重复成功回调不再写库 |
| 库存回补 | 已扣库存的订单取消或确认落单失败后，按原订单号退还库存 |

## 2. 需求与范围

依据 [支付服务 PRD V1.1](PRD.md)、[支付域业务速查](../../course/lessons/03-支付域.md) 和 [W3 支付域与交易闭环](../../course/weeks/W3-支付域与交易闭环.md)。

- 买家一次购买多个 SKU。服务端校验身份、查价、计算总额并请求整批扣库存，扣减成功后保存订单与明细。
- 买家可查本人订单详情、按状态分页、手动取消待支付订单。取消后退还库存。
- 支付渠道仅支持 `MOCK`。支持发起支付、支付查询和模拟成功回调。回调成功时，支付单转为成功，关联订单同步转为已支付。
- 本周不增加重复 SKU 合并规则或下单请求幂等。两次独立提交可能生成两笔订单，客户端遇到超时应先核对订单列表。
- 不做超时关单、真实支付、退款、分账、物流、优惠券、定时补偿或分布式事务。

**评审状态（2026-12-22）**　支付服务已有七条接口声明、三张表和基础鉴权，两个 FacadeImpl 仍为占位实现。下文描述目标设计。按账号查询买家、整批扣减与幂等回补尚需上游提供，联调前提见第 14 节。本次设计只规定支付侧如何调用和处理结果。

## 3. 用例

| 角色 | 用例 |
|---|---|
| 买家 | 提交购买清单、查看历史订单、取消待支付订单、发起模拟支付、查询结果 |
| 模拟支付调用方 | 使用订单所属买家的登录凭证触发成功回调，重复通知可安全返回 |
| 用户服务 | 按登录账号提供真实买家身份、账号状态和买家状态 |
| 商品服务 | 提供 SKU 与商品详情，按订单号处理整批库存扣减及回补 |

## 4. 领域模型

### 4.1 聚合划分

| 聚合根 | 内部对象与关联 | 职责 |
|---|---|---|
| Order | 包含 `List<OrderItem>`，用 `accountId` 校验归属，`buyerId` 记录买家 | 计算金额、固化快照、控制待支付订单的支付与取消、跟踪回补 |
| Payment | 通过 `orderNo` 引用订单 | 从订单取支付金额，复用初始化支付单，控制成功与失败流转 |

`BuyerInfo` 和 `SkuInfo` 是支付域使用的只读值对象。用户、商品服务的响应在 `infrastructure-port` 转换，领域对象不依赖上游 DTO。`OrderItem` 随订单保存，由订单仓储在写入明细时填入所属 `orderNo`。

### 4.2 关键不变性

- 购买清单至少一项，`skuId` 必填，每项 `quantity >= 1`。身份、价格、金额均来自服务端。
- 成交价用 `Long` 表示整数分。明细小计为单价乘数量，订单总额为全部小计之和，支付金额等于订单总额。先完成溢出检查，再扣库存。
- 账号与买家均须启用且相互匹配。后续访问按登录账号校验订单归属，支付单通过关联订单判定归属。
- 每个订单号最多一条支付记录。只有待支付订单能发起支付，失败支付单不可重建或改为成功。
- 成功支付与订单已支付在同一本地事务提交。取消订单时已有的初始化支付单同步转为失败。库存回补进度独立于订单终态。

### 4.3 状态

**订单状态机**

```mermaid
stateDiagram-v2
    [*] --> CREATED : 扣库存成功并落单
    CREATED --> PAID : 模拟支付成功
    CREATED --> CANCELLED : 买家取消
    PAID --> [*]
    CANCELLED --> [*]
```

**支付单状态机**

```mermaid
stateDiagram-v2
    [*] --> INIT : 首次发起
    INIT --> SUCCESS : 模拟支付成功
    INIT --> FAILED : 取消关联订单或支付失败
    SUCCESS --> [*]
    FAILED --> [*]
```

重复发起复用 `INIT`，重复成功回调直接返回 `SUCCESS`，两者均不改变状态或更新时间。本期没有独立的失败回调接口。取消时如尚未发起支付，无需创建支付单。

| 回补状态 | 进入条件 | 后续处理 |
|---|---|---|
| `NONE` | 新建订单，无需退还 | 订单取消时转 `PENDING` |
| `PENDING` | 取消已提交，尚未确认退还 | 提交后请求回补，失败或结果未知时保留并告警 |
| `SUCCESS` | 已确认库存退还 | 终态，不重复退还 |

## 5. 表结构

交易库为 `mall_trade`。表结构已在 [schema.sql](../pay-service-server/src/main/resources/schema.sql) 中定义。三表均使用 `BIGINT AUTO_INCREMENT` 主键，时间戳为毫秒，金额为分。通过业务单号关联，分别访问单表。

### orders

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 自增主键 |
| order_no | varchar(64) | 非空，业务订单号 |
| account_id | bigint | 登录账号 ID，非空，用于归属校验和分页 |
| buyer_id | bigint | 非空，用户服务返回的买家主键 |
| status | varchar(16) | 非空，默认 CREATED |
| amount | bigint | 非空，订单总金额 |
| stock_restore_status | varchar(16) | 非空，默认 NONE，取消后跟踪库存回补 |
| created_at / updated_at | bigint | 创建、更新时间 |
| version | int | 默认 0，保留骨架字段，状态流转以原状态为更新条件 |

现有 `uk_orders_no(order_no)` 唯一约束和 `idx_orders_buyer_status(buyer_id, status)`。按账号分页使用 `idx_orders_account_time(account_id, created_at, id)`。列表固定按 `created_at DESC, id DESC` 排序，可选状态在账号范围内过滤。用 MySQL `EXPLAIN` 检查带状态查询的扫描行数后，再决定是否增加含状态的联合索引。

### order_item

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 自增主键 |
| order_no | varchar(64) | 非空，所属订单号 |
| sku_id | bigint | 非空，购买规格 ID |
| product_name | varchar(128) | 商品名称快照，现有列可空，业务写入要求非空 |
| price | bigint | 非空，成交单价 |
| quantity | int | 非空，购买件数 |
| amount | bigint | 非空，明细小计 |
| created_at / updated_at | bigint | 创建、更新时间 |
| version | int | 默认 0 |

保留 `idx_order_item_order(order_no)`，支持单笔详情和当前页明细批量查询。

### payment

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 自增主键 |
| payment_no | varchar(64) | 非空，业务支付单号 |
| order_no | varchar(64) | 非空，关联订单号 |
| amount | bigint | 非空，取订单总金额 |
| status | varchar(16) | 非空，默认 INIT |
| idempotent_key | varchar(128) | 保留现有可空列，本期允许为空，不参与唯一性判定 |
| created_at / updated_at | bigint | 创建、更新时间 |
| version | int | 默认 0 |

保留唯一索引 `uk_payment_no(payment_no)` 和 `uk_payment_order(order_no)`。前者用于按支付单号定位，后者保证一个订单最多一张支付单。`channel` 仅在请求中校验，本期不新增渠道列。

## 6. 时序

### 鉴权与响应约定

七条路由均要求 `Authorization: Bearer <token>`，包括模拟回调。`TokenInterceptor` 校验签名和有效期，取 `sub` 作为 `accountId`，写入请求上下文，`afterCompletion` 中调用 `UserContextHolder.clear()`。骨架目前使用 `UserContext.clear()`，重构时与 W1 统一。OPTIONS、健康检查、Swagger 和 H2 控制台放行。

```mermaid
sequenceDiagram
    actor B as 买家
    participant I as TokenInterceptor
    participant C as Controller
    participant F as FacadeImpl
    participant A as CmdFacade / QueryFacade
    B->>I: 携带 Bearer Token
    alt 缺失、过期或无效
        I-->>B: 401
    else 凭证有效
        I->>I: 写入当前账号和角色
        I->>C: 放行业务请求
        C->>F: 校验 VO 并转换为契约参数
        F->>A: 分派读写，校验 BUYER 身份
        A-->>F: 返回契约结果或抛出业务异常
        F-->>C: 成功时包装 ApiResponse
        C-->>B: 返回响应，异常由全局处理器映射
        I->>I: afterCompletion 清理上下文
    end
```

下图省略共同入口。图中的领域门面位于 application，经领域仓储接口访问 `mall_trade`。外部调用经 Ability、Provider 和 Proxy 适配，上游请求均透传当前 Authorization。所有业务成功响应为 HTTP 200，`code=0`，`message="success"`。

### 6.1 下单

**业务流程**

```mermaid
flowchart TD
    A[接收购买清单] --> B[查询买家，校验身份及启用状态]
    B --> B1{买家校验通过？}
    B1 -->|否| B2[拒绝下单，不扣库存]
    B1 -->|是| C[查询 SKU 和商品，校验上架状态及库存]
    C --> C1{商品校验通过？}
    C1 -->|否| C2[返回商品不可售或库存不足，不扣库存]
    C1 -->|是| D[按实时单价计算总额，准备商品快照]
    D --> E[生成订单号，调用商品服务整批扣库存]
    E --> F{扣库存成功？}
    F -->|否| X[返回下单失败]
    F -->|是| G[本地事务保存待支付订单及全部明细]
    G --> H{落单成功？}
    H -->|是| I[返回订单号、总金额及明细]
    H -->|否| J[回滚本地事务，调用库存回补]
    J --> K[回补失败则记录告警，返回下单失败]
```

清单、买家、商品及计价校验不通过时直接返回，不扣库存。商品查询按购买项处理，同一商品详情在请求内复用。预查库存用于提前拦截，最终由商品服务在整批扣减时校验。订单及全部明细通过 `TransactionTemplate` 一起提交或回滚，库存回补在事务外执行。


**跨服务时序**　买家查询、批量扣减和回补为待联调能力。下单失败分为扣库存失败和落单失败，库存回补失败记录告警。红色区域表示本地事务结束后执行的补偿。

```mermaid
sequenceDiagram
    actor B as 买家
    participant A as OrderCmdFacadeImpl
    participant D as OrderDomainFacade
    participant U as UserProxy
    participant P as ProductProxy
    participant DB as mall_trade
    B->>A: POST /api/orders
    A->>D: 按 accountId 核验买家
    D->>U: 透传 Authorization，按账号查询买家
    U-->>D: buyerId、accountId、账号及买家状态
    break 买家不存在、禁用或身份不匹配
        D-->>B: 403，不扣库存
    end
    loop 逐项查询，本次请求内复用同一商品详情
        A->>D: 查询 skuId
        D->>P: 透传 Authorization，GET /internal/skus/{skuId}
        P-->>D: productId、price、stock、status
        opt 当前请求首次遇到该 productId
            D->>P: GET /api/products/{id}
            P-->>D: name、status
        end
        D-->>A: 可售规格、名称与成交价
    end
    A->>A: 静态领域服务校验计价，生成订单号及快照
    A->>D: 按订单号和购买清单扣库存
    D->>P: 请求整批扣减，禁用自动重试
    break 扣库存失败
        P-->>D: 扣库存失败
        D-->>A: 终止下单
        A-->>B: 返回错误，不落单
    end
    P-->>D: 整批扣减成功
    D-->>A: 确认已扣减
    rect rgb(230, 244, 255)
        Note over A,DB: TransactionTemplate 仅覆盖本地写入
        A->>D: save(order)
        D->>DB: INSERT orders 和全部 order_item
        DB-->>A: 事务完成结果
    end
    alt 提交成功
        A-->>B: CREATED、总金额和明细
    else 落单失败，本地事务回滚
        rect rgb(255, 232, 232)
            A->>D: 请求原订单库存回补
            D->>P: 按原订单号幂等回补
            P-->>D: 回补结果
            D-->>A: 回补失败时记录 ERROR 告警
        end
        A-->>B: 返回原始落单错误
    end
```

### 6.2 订单详情

```mermaid
sequenceDiagram
    actor B as 买家
    participant Q as OrderQueryFacadeImpl
    participant O as OrderDomainFacade
    participant R as OrderRepository
    B->>Q: GET /api/orders/{orderNo}
    Q->>O: 查询本账号的订单
    O->>R: 按 orderNo 和 accountId 查询主表
    alt 无匹配记录
        O-->>B: 404，ORDER_NOT_FOUND
    else 查到订单
        O->>R: 按 orderNo 查询明细，按 id 升序
        R-->>O: 已保存的商品名称、单价、数量和小计
        O-->>Q: Order 含 items
        Q-->>B: OrderResponse
    end
```

### 6.3 订单分页

```mermaid
sequenceDiagram
    actor B as 买家
    participant Q as OrderQueryFacadeImpl
    participant O as OrderDomainFacade
    participant R as OrderRepository
    B->>Q: GET /api/orders/page
    Q->>Q: 校验 page、size 和可选 status
    Q->>O: page(accountId, page, size, status)
    O->>R: 统计并按时间倒序查询当前页
    alt 本页为空
        R-->>O: 空列表，保留分页总数
    else 有订单
        R->>R: 按当前页 orderNo 集合一次查询明细
        R->>R: 按 orderNo 分组回填，保持主表顺序
        R-->>O: 当前页订单及快照
    end
    O-->>Q: PageResult
    Q-->>B: list、total、page、size
```

### 6.4 取消订单

**业务流程**

```mermaid
flowchart TD
    A[提交取消请求] --> B[开启本地事务，按当前账号锁定订单]
    B --> C{本人订单存在？}
    C -->|否| D[结束事务，返回订单不存在]
    C -->|是| E{订单为待支付？}
    E -->|否| F[结束事务，拒绝取消]
    E -->|是| G[查询关联支付单，有 INIT 则改为 FAILED]
    G --> H[订单改为 CANCELLED，回补状态置 PENDING]
    H --> I{本地事务成功？}
    I -->|否| J[回滚事务，返回取消失败，不回补库存]
    I -->|是| K[提交事务后，按原订单号回补库存]
    K --> L{回补成功？}
    L -->|是| M[回补状态更新为 SUCCESS]
    L -->|否| N[保留 PENDING，记录回补失败告警]
    M --> O[返回取消成功]
    N --> O
```

**跨服务时序**

```mermaid
sequenceDiagram
    actor B as 买家
    participant A as OrderCmdFacadeImpl
    participant O as OrderDomainFacade
    participant P as PaymentDomainFacade
    participant S as 商品服务
    B->>A: POST /api/orders/{orderNo}/cancel
    rect rgb(230, 244, 255)
        Note over A,P: TransactionTemplate 开启本地事务
        A->>O: 按账号与订单号锁定订单
        break 订单不存在或状态非 CREATED
            O-->>B: 404 或 409，不回补
        end
        A->>P: 按 orderNo 查询支付单当前状态
        opt 已有 INIT 支付单
            A->>P: 条件更新 INIT 到 FAILED
        end
        A->>O: 条件更新 CREATED 到 CANCELLED，回补置 PENDING
        Note over A,P: 任一必要更新失败则全部回滚，成功提交后释放锁
    end
    A->>O: 提交后发起回补
    O->>S: 经 ProductAbility 按原订单号回补
    S-->>O: 返回回补结果
    O-->>A: 回补是否已确认
    alt 确认已回补
        A->>O: 独立短事务将 PENDING 改为 SUCCESS
    else 回补失败
        A->>A: 保留 PENDING 并记录 ERROR
    end
    A-->>B: 订单已取消，data 为 null
```

取消成功以本地取消事务提交为准。回补结果单独跟踪，避免用户重复取消。若支付单已为 `FAILED`，保持其终态，待支付订单仍可取消。若发现 `CREATED` 配 `SUCCESS` 的异常组合，拒绝取消并告警。

### 6.5 发起支付

**业务流程**

```mermaid
flowchart TD
    A[提交订单号和 MOCK 渠道] --> B{参数有效？}
    B -->|否| C[返回参数错误]
    B -->|是| D[开启本地事务，按当前账号锁定订单]
    D --> E{本人订单存在？}
    E -->|否| F[结束事务，返回订单不存在]
    E -->|是| G{订单为待支付？}
    G -->|否| H[结束事务，拒绝发起支付]
    G -->|是| I{已有支付单？}
    I -->|有 INIT| J[结束事务，返回原支付单]
    I -->|有终态支付单| H
    I -->|没有| K[使用订单金额创建 INIT 支付单]
    K --> L{本地事务成功？}
    L -->|是| M[提交事务，返回新支付单]
    L -->|否| N[回滚事务，返回发起支付失败]
```

**发起支付时序**

```mermaid
sequenceDiagram
    actor B as 买家
    participant A as PaymentCmdFacadeImpl
    participant O as OrderDomainFacade
    participant P as PaymentDomainFacade
    B->>A: POST /api/payments
    A->>A: 校验 orderNo 和 MOCK 渠道
    Note over A,P: 本地事务开始
    A->>O: 按账号与订单号锁定订单
    break 非本人订单、订单不存在或非 CREATED
        O-->>B: 404 或 409
    end
    A->>P: 按 orderNo 查询支付单
    alt 已有 INIT
        P-->>A: 复用支付单
    else 尚无记录
        A->>P: 生成 paymentNo，按订单金额保存 INIT
        P-->>A: 新支付单
    else 已有终态记录
        P-->>B: 409，禁止创建第二笔
    end
    Note over A,P: 提交后释放订单锁
    A-->>B: PaymentResponse
```

### 6.6 支付查询

```mermaid
sequenceDiagram
    actor B as 买家
    participant Q as PaymentQueryFacadeImpl
    participant P as PaymentDomainFacade
    participant O as OrderDomainFacade
    B->>Q: GET /api/payments/{paymentNo}
    Q->>P: 按 paymentNo 查支付单
    break 支付单不存在
        P-->>B: 404，PAYMENT_NOT_FOUND
    end
    Q->>O: 以 orderNo 和 accountId 核验订单归属
    alt 属于本人
        Q-->>B: 支付单号、订单号、金额和状态
    else 无匹配订单
        Q-->>B: 404，PAYMENT_NOT_FOUND
    end
```

### 6.7 模拟支付成功

**业务流程**

```mermaid
flowchart TD
    A[接收模拟支付成功回调] --> B[按支付单号查询关联订单号]
    B --> C{支付单存在？}
    C -->|否| D[返回支付单不存在]
    C -->|是| E[开启本地事务，先锁本人订单，再锁支付单]
    E --> F{订单归属当前账号？}
    F -->|否| G[结束事务，返回支付单不存在]
    F -->|是| H{支付单已为 SUCCESS？}
    H -->|是| I[结束事务，幂等返回成功，不重复更新]
    H -->|否| J{支付单为 INIT 且订单待支付？}
    J -->|否| K[结束事务，拒绝非法状态流转]
    J -->|是| L[同一事务将支付单改为 SUCCESS，订单改为 PAID]
    L --> M{本地事务成功？}
    M -->|是| N[提交事务，返回支付成功]
    M -->|否| O[回滚两项更新，返回回调处理失败]
```

**本地事务时序**

```mermaid
sequenceDiagram
    actor B as 买家
    participant A as PaymentCmdFacadeImpl
    participant O as OrderDomainFacade
    participant P as PaymentDomainFacade
    B->>A: POST /api/payments/{paymentNo}/mock-success
    A->>P: 按 paymentNo 定位 orderNo，不锁支付单
    break 支付单不存在
        P-->>B: 404，PAYMENT_NOT_FOUND
    end
    Note over A,P: 本地事务，先锁订单再锁支付单
    A->>O: 按 orderNo 和 accountId 锁定本人订单
    break 无匹配订单
        O-->>B: 404，PAYMENT_NOT_FOUND
    end
    A->>P: 按 paymentNo 和 orderNo 加锁重读
    alt 支付单为 SUCCESS
        A-->>B: 幂等返回成功，不执行更新
    else 支付单为 INIT 且订单为 CREATED
        A->>P: INIT 到 SUCCESS，检查影响行数
        A->>O: CREATED 到 PAID，检查影响行数
        Note over A,P: 两次更新都成功才提交，否则回滚
        A-->>B: 提交成功后返回 SUCCESS
    else 支付单失败或订单状态非法
        A-->>B: 409，INVALID_STATUS
    end
```

## 7. 接口设计

沿用 [OrderFacade](../pay-service-client/src/main/java/com/xingyun/training/pay/client/facade/OrderFacade.java) 与 [PaymentFacade](../pay-service-client/src/main/java/com/xingyun/training/pay/client/facade/PaymentFacade.java) 的路径及字段。表中返回值为 `ApiResponse.data`。

### 订单

| 方法 | 路径 | 主要参数 | 返回 | 时序 |
|---|---|---|---|---|
| POST | `/api/orders` | `items[]`，每项含 `skuId`、`quantity` | OrderResponse | §6.1 |
| GET | `/api/orders/{orderNo}` | 订单号 | OrderResponse | §6.2 |
| GET | `/api/orders/page` | `page=1`、`size=10`，可选 `status` | PageResult<OrderResponse> | §6.3 |
| POST | `/api/orders/{orderNo}/cancel` | 订单号，无正文 | null | §6.4 |

`page`、`size` 均为正整数，`status` 传入时必须对应订单枚举。分页结果包含 `list`、`total`、`page`、`size`。请求 VO 对清单使用嵌套校验，拒绝空清单、空元素和非法数量。

**下单示例**

```json
{
  "items": [
    {"skuId": 101, "quantity": 2},
    {"skuId": 102, "quantity": 1}
  ]
}
```

**下单与详情响应示例**

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "orderNo": "ORDa86c31f2169241e3a841f479ad5f8632",
    "buyerId": 23,
    "status": "CREATED",
    "amount": 4500,
    "items": [
      {"skuId": 101, "productName": "纯棉短袖", "price": 1000, "quantity": 2, "amount": 2000},
      {"skuId": 102, "productName": "运动长裤", "price": 2500, "quantity": 1, "amount": 2500}
    ],
    "createdAt": 1797907200000
  }
}
```

### 支付

| 方法 | 路径 | 主要参数 | 返回 | 时序 |
|---|---|---|---|---|
| POST | `/api/payments` | `orderNo`、`channel` 必填 | PaymentResponse | §6.5 |
| GET | `/api/payments/{paymentNo}` | 支付单号 | PaymentResponse | §6.6 |
| POST | `/api/payments/{paymentNo}/mock-success` | 支付单号，无正文 | PaymentResponse | §6.7 |

**发起支付示例**

```json
{
  "orderNo": "ORDa86c31f2169241e3a841f479ad5f8632",
  "channel": "MOCK"
}
```

**首次发起和重复发起的响应示例**

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "paymentNo": "PAYb458ca1989b8498c8500751bf2e5e119",
    "orderNo": "ORDa86c31f2169241e3a841f479ad5f8632",
    "amount": 4500,
    "status": "INIT"
  }
}
```

模拟成功后，支付查询返回同一 `paymentNo`、`orderNo` 和 `amount`，状态为 `SUCCESS`。订单详情及分页中该订单状态为 `PAID`。

### 上游契约

| 能力 | 支付侧调用与需要的数据 | 当前状态 |
|---|---|---|
| 按账号查买家 | 拟沿用 W2 卖家查询方式，`BuyerFacade.detailByAccountId(accountId)`，建议 `GET /api/buyers/account/{accountId}`。需核对买家 ID、关联账号和双方启用状态 | 用户服务已有内部 `getByAccountId`，对外方法及账号状态返回方式待补齐 |
| 查询规格 | `GET /internal/skus/{skuId}`，取 `id, productId, price, stock, status` | [ProductFacade](../../product-service/product-service-client/src/main/java/com/xingyun/training/product/client/facade/ProductFacade.java) 已声明 |
| 查询所属商品 | `GET /api/products/{id}`，取 `name, status` | 已声明。同一次请求按 `productId` 复用结果 |
| 批量扣库存 | 传订单号及完整 `skuId, quantity` 清单。要求整批成功或整批失败，相同订单不得重复扣减 | 现有 `POST /internal/skus/{skuId}/deduct` 仅支持单项，批量接口待确认 |
| 幂等回补 | 根据原订单号退还实际扣减的全部库存，重复请求不能重复增加库存 | 回补接口待确认，商品侧内部实现留待评审 |

## 8. 关键方案

### 8.1 登录身份与跨服务调用

[登录实现](../../user-service/user-service-application/src/main/java/com/xingyun/training/user/application/facade/cmd/impl/AccountCmdFacadeImpl.java) 将账号主键同时写入 `accountId` 和 `userId`。例如账号 100 关联买家 23，查询用户服务要传 100，落单应保存 `account_id=100`、`buyer_id=23`。直接用 100 调用现有 `BuyerFacade.detail(buyerId)` 可能查到其他买家。

下单时校验角色为 `BUYER`、返回账号一致且账号与买家均启用。后续接口基于有效凭证和本地 `account_id` 判断归属，不重复查用户服务。已签发的有效凭证在账号被禁用后仍可能访问历史订单，实时启用校验限于下单。以本人账号为查询条件，未匹配时按对应资源不存在处理，避免暴露他人的单号。

参照 [W2 UserProxy](../../product-service/product-service-infrastructure-port/src/main/java/com/xingyun/training/product/infrastructure/port/rpc/user/UserProxy.java)，在 `infrastructure-port` 引入两个上游 client，复用其 Feign 接口。`RequestInterceptor` 透传 Authorization，启动类显式扫描所需客户端。Proxy 校验 HTTP 状态及业务码，转换上游响应，禁止记录完整 Token。库存写请求关闭自动重试。

### 8.2 服务端计价与快照

1. 用 SKU 响应的 `id` 映射 `skuId`，校验规格启用、单价为正且库存满足本项数量。用 `productId` 查询详情，校验商品 `status=ON`，从 `name` 取得商品名称。
2. 用请求内的 Map 复用同一商品详情。若三个规格属于两件商品，查询三次 SKU、两次商品详情。名称缺失时中止，禁止以规格描述冒充商品名。
3. 用 `Math.multiplyExact(price, quantity.longValue())` 算小计，`Math.addExact` 汇总，溢出转换为参数错误。示例总额为 `1000 × 2 + 2500 × 1 = 4500` 分。
4. 全部校验通过后请求批量扣减。预查库存仅用于提前拒绝，最终可售性和扣减数量由商品侧在扣减时校验。整批成功后保存已计算的明细及总额。
5. 成交价以本次 SKU 查价结果为准。分次读取无法保证查价与扣减之间价格绝对不变。订单提交后只读本地快照，不受后续更名、调价和下架影响。

### 8.3 单号与本地事务

`id` 用自增主键。业务号在应用层使用 `UUID.randomUUID()` 去除横杠，加 `ORD` 或 `PAY` 前缀，共 35 个字符。订单号在远程扣减前生成，扣减、落单、回补和告警共用该号。随机单号会增加二级索引写入成本，分页使用创建时间与主键排序。

| 操作 | 本地事务范围 | 事务外工作 |
|---|---|---|
| 下单 | `OrderCmdFacadeImpl` 通过 `TransactionTemplate` 保存主表和所有明细 | 先校验、计价、扣库存，落单失败后回补 |
| 取消 | `OrderCmdFacadeImpl` 通过 `TransactionTemplate` 锁订单、处理支付单并写入 CANCELLED 和 PENDING | 提交后回补，确认成功后用另一短事务更新回补状态 |
| 发起支付 | `PaymentCmdFacadeImpl` 写方法使用 `@Transactional`，锁订单、查重、必要时新增支付单 | 无远程调用 |
| 模拟成功 | `PaymentCmdFacadeImpl` 写方法使用 `@Transactional`，定位订单、按固定顺序加锁并联动更新 | 无远程调用 |

下单与取消入口不包外层事务，保证模板返回时局部事务已经结束。补偿只针对订单持久化事务失败，响应转换或网络回写失败不能触发已提交订单的回补。禁止同类自调用绕过代理。

### 8.4 支付幂等与并发控制

所有写竞争统一先锁目标订单，再读写关联支付单。回调按支付单号做首次普通查询仅用于定位订单。取得订单锁后，使用加锁查询读取支付单当前值，避免 MySQL 可重复读下沿用之前的快照。

```sql
SELECT id, order_no, account_id, status, amount
FROM orders
WHERE order_no = ? AND account_id = ?
FOR UPDATE;

SELECT id, payment_no, order_no, status, amount
FROM payment
WHERE order_no = ?
FOR UPDATE;
```

1. **查询复用**　仅 `CREATED` 可以发起。已有 `INIT` 返回原记录，未找到才新增。`PAID` 再次发起为 `DUPLICATE_PAY`，`CANCELLED` 或已有 `FAILED` 拒绝发起。
2. **唯一约束**　`uk_payment_order` 防止插入第二张支付单。若仍发生该索引冲突，结束失败事务后通过新事务重新校验归属、订单状态与支付单，满足条件才复用。其他唯一冲突走 `CONFLICT`。
3. **条件流转**　重复成功回调直接返回。首次成功时执行下列更新，每条影响行数必须为 1，否则抛业务异常回滚两张表。

```sql
UPDATE payment SET status = 'SUCCESS', updated_at = ?
WHERE payment_no = ? AND order_no = ? AND status = 'INIT';

UPDATE orders SET status = 'PAID', updated_at = ?
WHERE order_no = ? AND account_id = ? AND status = 'CREATED';
```

取消时使用相同锁顺序。存在初始化支付单才执行第一条更新，第二条更新将取消和待回补标记一起写入。

```sql
UPDATE payment SET status = 'FAILED', updated_at = ?
WHERE order_no = ? AND status = 'INIT';

UPDATE orders
SET status = 'CANCELLED', stock_restore_status = 'PENDING', updated_at = ?
WHERE order_no = ? AND account_id = ? AND status = 'CREATED';
```

| 先提交的操作 | 后到请求看到的状态 | 处理结果 |
|---|---|---|
| 首次发起 | CREATED + INIT | 再发起复用原单。若随后取消，支付单转 FAILED |
| 模拟成功 | PAID + SUCCESS | 重复回调成功，取消或再次发起返回 409 |
| 取消 | CANCELLED，支付单不存在或 FAILED | 再次取消、发起支付或对原失败单回调均返回 409 |

### 8.5 库存补偿与告警

下单的前置校验不通过时直接拒绝，不扣库存。执行阶段只展开以下两类失败。

| 失败分支 | 支付侧处理 |
|---|---|
| 扣库存失败 | 终止下单，不生成订单，返回失败 |
| 扣库存成功，但生成订单失败 | 本地事务回滚订单及全部明细，在事务外按原订单号同步回补库存，返回下单失败 |

库存回补失败时记录 `ERROR` 告警，包含订单号、SKU 与数量、失败阶段和异常摘要。本期不增加自动重试、定时补偿或独立恢复流程。禁止输出密码、密钥或完整凭证。

补偿只针对订单持久化事务失败。订单已提交成功后，响应转换或返回异常不能触发库存回补。

取消订单沿用已确认的回补状态字段。取消事务提交后调用库存回补，成功则将 `PENDING` 更新为 `SUCCESS`，失败则保留 `PENDING` 并告警。回补失败不撤销已提交的取消结果，也不通过重复取消触发补偿。

### 8.6 分页与明细回填

主表按 `account_id` 过滤，按需追加 `status`，排序为 `created_at DESC, id DESC`。统计总数并取当前页后，以 `order_no IN (...)` 批量查询明细，按 `id` 升序分组回填。非空页通常执行三条 SQL，空页跳过明细查询。查询不依赖实时商品数据。

## 9. 错误码

依据 [PayServiceErrorCode](../pay-service-common/src/main/java/com/xingyun/training/pay/common/exception/PayServiceErrorCode.java) 与 [GlobalExceptionHandler](../pay-service-application/src/main/java/com/xingyun/training/pay/application/config/GlobalExceptionHandler.java)。下表为支付侧对外语义。

| HTTP | 业务码 | 枚举 | 触发条件 |
|---|---|---|---|
| 200 | 0 | SUCCESS | 正常完成、复用 INIT、重复成功回调 |
| 400 | 400 | PARAM_ERROR | 清单、数量、分页参数、状态枚举、渠道非法，金额溢出，预查 SKU 不存在或不可售 |
| 401 | 401 | UNAUTHORIZED | 凭证缺失、无效或过期 |
| 403 | 403 | FORBIDDEN | 非买家角色，下单时账号或买家不存在、禁用、身份不匹配 |
| 404 | 404 | NOT_FOUND | 通用资源不存在，订单和支付单优先使用专用码 |
| 404 | 5001 | ORDER_NOT_FOUND | 按当前账号未查到订单 |
| 404 | 5101 | PAYMENT_NOT_FOUND | 支付单不存在或不属于本人 |
| 409 | 409 | CONFLICT | 无法按业务规则复用的唯一键冲突 |
| 409 | 5102 | STOCK_NOT_ENOUGH | 库存不足或商品侧明确因库存条件拒绝整批扣减 |
| 409 | 5103 | DUPLICATE_PAY | 对已支付订单再次发起支付 |
| 409 | 5104 | INVALID_STATUS | 非待支付订单取消、已取消订单发起支付、失败单转成功等非法流转 |
| 500 | 500 | INTERNAL_ERROR | 上游调用结果未知、响应异常、本地持久化异常等系统故障 |

上游业务码仅在适配层识别。商品服务当前单项扣减的 `4202` 可同时表示下架、禁用或库存不足，联调需明确批量接口的错误语义。网络超时不能映射成库存不足。

## 10. 测试

下列用例为评审和后续实现的验收目标。

### 10.1 主流程验收

| 用例 | 操作 | 预期结果 |
|---|---|---|
| 身份和计价 | 账号 100 关联买家 23，按 §7 提交两项清单，附加伪造总价 | 订单记录 100 和 23，明细 2000、2500 分，总额 4500 分，整批扣减一次 |
| 快照稳定 | 下单后改变上游商品名称、价格和上架状态 | 详情和分页仍返回原名称、单价及 4500 分，无商品查询。可用测试替身模拟上游变更 |
| 支付闭环 | 连续两次发起，再连续两次模拟成功 | 发起返回相同单号，库中仅一笔支付。回调均成功，第二次不写库，支付金额 4500，订单为 PAID |
| 主动取消 | 分别取消未发起支付、已有 INIT 的订单 | 前者没有支付单，后者支付单转 FAILED。订单均为 CANCELLED，确认回补后标记 SUCCESS |
| 买家分页 | 两账号、多状态、相同创建时间，查询首页、筛选和越界页 | 只返回本人订单，排序稳定，明细归属正确。空页返回空数组并保留 total |

### 10.2 异常与并发验收

| 用例 | 预期结果与副作用断言 |
|---|---|
| 无凭证、卖家访问、禁用买家下单 | 分别返回 401、403、403。禁用时不扣库存、不写订单 |
| 他人单号查询、取消、支付、回调 | 订单返回 404/5001，支付单返回 404/5101，状态和库存不变 |
| 空清单、数量为零、金额溢出、非 MOCK | 400/400，拒绝后无写入 |
| SKU 不存在、禁用、商品下架或库存不足 | 预校验不可售为 400/400，库存不足为 409/5102，不保存订单 |
| 第二项库存竞争失败 | 整批扣减失败，商品侧第一项库存不变，支付侧两表均无新增 |
| 扣减成功后写第二条明细失败 | 主表和全部明细回滚。按原订单号回补一次，回补失败可根据告警定位清单 |
| 取消提交后回补失败 | 订单保持 CANCELLED，回补状态 PENDING。核实已回补后可条件更新为 SUCCESS |
| 同一订单并发发起和并发回调 | 待支付期间只有一笔 INIT，成功回调只更新一次，两表终态一致 |
| 支付单更新后订单更新失败 | 整个事务回滚，仍为 INIT 和 CREATED |
| 取消与成功回调并发 | 只能出现 PAID + SUCCESS 或 CANCELLED + FAILED，已支付订单不回补 |
| 终态重入 | 已支付再次发起为 409/5103。重复取消、已取消再支付、FAILED 回调为 409/5104 |

### 10.3 分层测试与执行

- **领域与转换**　JUnit 5 覆盖枚举非法值、金额边界、快照及状态机。Converter 直接调用静态实例，覆盖字段映射、空值和集合，目标覆盖率 100%。
- **应用编排**　Mockito 验证禁用买家不发起扣减，远程失败时 `verify(orderRepository, never()).save(any())`，重复回调不更新，两类补偿使用原订单号。
- **仓储与集成**　验证条件更新行数和唯一约束。用 `@SpringBootTest` + H2 执行真实落库、分页及事务回滚。MySQL 8 用独立连接并发验证锁等待、重读和最终状态。
- **三服务联调**　验证凭证透传、账号映射、整批库存变更与补偿，保留 Swagger 响应、库表前后状态及关键告警。目标行覆盖率 ≥ 70%、分支 ≥ 50%，结业分别达到 80%、60%。

上游契约就绪后，从仓库根目录准备 client 依赖并运行支付服务测试。

```powershell
mvn -f user-service/pom.xml -pl user-service-client -am -DskipTests install
mvn -f product-service/pom.xml -pl product-service-client -am -DskipTests install
mvn -f pay-service/pom.xml clean test
```

## 11. 发布与回滚

- **本地验证**　支付服务监听 8083，默认配置使用 H2 内存库并执行 `schema.sql`。检查 `/actuator/health` 和 `/swagger-ui.html`。脚本包含删表语句，仅用于可重建的测试库。
- **联调准备**　启用 `nacos` 配置，确认用户服务 8081、商品服务 8082 与支付服务处于同一发现环境。核对客户端和服务端版本、JWT 配置及 Authorization 透传，按 §10 跑通用例。
- **数据库变更**　`mysql` 配置关闭自动建表。持久库先备份，再增量增加回补字段、账号列和索引。有历史订单时先允许账号列为空，通过用户服务核实对应关系并回填，核验后再设非空。禁止直接复制 `buyer_id` 作为账号 ID。
- **回滚**　暂停交易写入，核对处理中订单、PENDING 及库存回补失败告警。恢复兼容的应用和配置，保留业务记录与新增列。旧版缺少账号写入能力时，先处理列约束兼容性再恢复写入。逐单核实库存，避免重复退还。

## 12. 工作量

按支付侧开发与验证估算，不含上游改造和等待联调的时间。

| 项 | 人日 |
|---|---:|
| 需求、契约、模型及表结构评审 | 0.5 |
| 买家与商品适配、下单计价、快照和补偿 | 1.5 |
| 订单查询、分页与取消 | 1 |
| 支付单、幂等及并发状态流转 | 1 |
| 分层测试、联调和演示 | 1 |
| 合计 | 5 |

按 PRD 排期，12 月 21 日需求评审，12 月 23 日方案与用例评审，12 月 25 日提测演示及走查，12 月 27 日前完成分支提交。

## 13. 代码结构

以下为七模块的目标职责，按 [DDD 与工程规范](../../course/lessons/05-DDD与规范.md) 分步落地。

```text
pay-service
├── pay-service-common               错误码、枚举、常量、统一响应和分页对象
├── pay-service-client               OrderFacade、PaymentFacade、Request、Response
├── pay-service-domain               Order、OrderItem、Payment、静态领域服务、仓储和能力接口
├── pay-service-application          Controller、VO、Converter、FacadeImpl、读写门面、领域门面、Provider
├── pay-service-infrastructure       三组 PO、Mapper、POConverter、两个聚合仓储实现
├── pay-service-infrastructure-port  UserProxy、ProductProxy、能力实现、RPC 转换、Feign 凭证透传
└── pay-service-server               启动类、配置、schema.sql 和集成测试
```

- 将占位 `@RestController` 拆为独立 Controller 与 `@Service` 门面。Controller 负责 VO 校验及转换，公开门面实现 client 契约，分别转交 CmdFacade 或 QueryFacade。
- 写门面编排跨聚合操作，读门面组装查询结果。领域门面只处理本聚合，通过仓储接口访问数据，通过能力接口调用外部服务。各层门面禁止同层互调。
- `OrderDomainService` 和 `PaymentDomainService` 用静态方法承载计价、快照和流转规则。领域层不依赖 Spring、Web、MyBatis 或上游 client。
- 仓储单对象查询返回 `Optional`，领域门面处理缺失。新增与条件更新分离。Mapper 继承 `BaseMapper<PO>` 并保持空接口，MapStruct 禁用 builder，以静态 `INSTANCE` 使用。

## 14. 第三周作业边界

| 事项 | 当前情况 | 评审与联调要求 |
|---|---|---|
| 支付侧实现 | 七条路由为骨架，现有三表未包含账号与回补字段 | 按 §5 和 §6 补齐支付侧流程，按 §10 验收 |
| 用户服务 | [BuyerDomainFacadeImpl](../../user-service/user-service-application/src/main/java/com/xingyun/training/user/application/facade/domain/impl/BuyerDomainFacadeImpl.java) 已支持按账号查买家，[BuyerFacade](../../user-service/user-service-client/src/main/java/com/xingyun/training/user/client/facade/BuyerFacade.java) 尚未公开 | 用户侧补齐接口并发布匹配的 client，联调用账号 ID 与买家 ID 不同的数据 |
| 商品查询 | SKU 响应没有商品名称 | 支付侧组合现有 SKU 和商品详情查询，不要求扩充查询响应 |
| 库存协作 | 当前只有单项扣减，未提供整批扣减和回补 | 双方确认订单号、清单、整批结果、重复请求语义。库存操作记录表是否需要由商品侧另行评审 |
| 验收证据 | 评审稿阶段尚无真实联调结论 | 上游就绪前可用 Mockito、H2 验证支付侧逻辑。真实库存与回补结果须在三服务联调时核实 |
