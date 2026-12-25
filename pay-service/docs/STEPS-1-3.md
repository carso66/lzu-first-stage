# W3 第1～3步完成内容与回顾顺序

本文件记录本次实际代码调整。TECH.md 仍为总体设计稿，其中旧包路径以本文和源码为准。

## 1. 本阶段范围

| 步骤 | 已完成的定义 | 后续实现位置 |
|---|---|---|
| 1 领域模型与错误码 | 订单/支付聚合、状态/渠道枚举、公共明细 DTO、统一错误码、常量 | 计价、状态流转判断、金额溢出处理在第4/9步定义与实现 |
| 2 Client 对外契约 | 保留七条 HTTP 路径和原 Facade 方法，规范 Request/Response 分包，补充输入校验 | Controller、VO、Converter 及完整业务 HTTP 验收在第11步 |
| 3 应用编排接口 | 四个 Cmd/Query 接口及七个用例方法 | Cmd/Query 实现、事务、幂等、归属检查在第10步 |

这三步完成的是“先定义”的部分。现有 OrderFacadeImpl、PaymentFacadeImpl 的业务方法仍为 TODO，不能据此宣称下单、支付闭环已完成。取消订单保持选修入口。

## 2. 从第二周迁移过来的认识

| 第二周 | 第三周 | 职责 |
|---|---|---|
| Product | Order | 聚合根，管理一组具有共同业务边界的数据 |
| Sku | OrderItem | 聚合内实体，随订单保存成交明细 |
| 商品 Cmd/Query | 订单 Cmd/Query、支付 Cmd/Query | 分开定义写用例与读用例 |
| ProductStatus | OrderStatusEnum、PaymentStatusEnum | 用有名字的值表达状态，避免任意字符串进入领域 |

Payment 是独立聚合，通过 orderNo 关联订单。支付成功联动两种聚合，需要后续 Cmd 在同一本地事务中组织，领域门面之间不互调。

## 3. 第1步文件和模型

以下路径相对于各模块的 `src/main/java/com/xingyun/training/pay`。

| 模块 | 文件 | 需要理解的内容 |
|---|---|---|
| domain | domain/aggregate/order/root/Order.java | 订单号、买家档案 ID、状态、Long 分总金额、明细集合 |
| domain | domain/aggregate/order/entity/OrderItem.java | skuId、商品名称与单价快照、数量、小计、内部扣减编号 |
| domain | domain/aggregate/payment/root/Payment.java | 支付号、关联订单号、Long 分金额、状态、内部幂等追踪字段 |
| domain | domain/model/BaseEntity.java | 数据库 ID、毫秒时间戳、version 及 INITIAL_VERSION |
| common | common/enums/order/OrderStatusEnum.java | CREATED、PAID、CANCELLED；严格 from(String) |
| common | common/enums/payment/PaymentStatusEnum.java | INIT、SUCCESS、FAILED；严格 from(String) |
| common | common/enums/payment/PaymentChannelEnum.java | 本阶段渠道定义为 MOCK |
| common | common/exception/PayServiceErrorCode.java | 保持原数字业务码不变，规范错误码名称和位置 |
| common | common/exception/BizException.java | 只允许传入 PayServiceErrorCode 枚举 |
| common | common/domain/dto/OrderItemDTO.java | 公共成交明细，不向客户端暴露 deductRequestId |
| common | common/domain/constants | HTTP 路径、编号长度、分页默认值和边界 |

Order、OrderItem、Payment 都是纯数据对象，不依赖 Spring、Web、MyBatis。旧 Order.markPaid/cancel 只是无条件赋值，已移除，避免把它们误用为状态机。原 OrderTest 只验证这两个直接赋值方法，随方法一并移除；合法及非法状态机测试应在第9步覆盖真实领域规则。本阶段新增枚举解析与契约测试。

### 3.1 模型规则与后续约束

- buyerId 对应 buyer.id，不能用 account.id 替代。
- price、amount 为 Long，单位分。单价乘数量和总额累加在第9步使用精确运算检查溢出。
- quantity 为正整数；重复 skuId 在第10步合并，合并过程同样检查溢出。
- 商品名称、单价在下单时固化。订单查询读取 Pay 保存的快照。
- deductRequestId 是内部字段，为 TECH 已规划的按编号扣减、回补保留。当前 schema 尚无对应列，第5步需核对并新增，不能声称已可持久化。
- idempotentKey 不是客户端输入，也不能替代 payment.order_no 的唯一索引。

### 3.2 状态定义

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> PAID: 支付成功
    CREATED --> CANCELLED: 取消，选修
    PAID --> [*]
    CANCELLED --> [*]
```

```mermaid
stateDiagram-v2
    [*] --> INIT
    INIT --> SUCCESS: 模拟成功
    INIT --> FAILED: 支付失败
    SUCCESS --> [*]
    FAILED --> [*]
```

枚举只定义取值和解析；流转规则由后续 DomainService 校验。from(null)、from(空白)、大小写变体及未知值都抛 PARAM_ERROR。可选分页状态为 null 时不执行解析，表示不筛选。重复 SUCCESS 回调的幂等处理属于后续应用用例。

## 4. 第2步：请求和响应

请求包：`client/domain/request/order`、`client/domain/request/payment`。

响应包：`client/domain/response/order`、`client/domain/response/payment`。

| 请求 | 字段与约束 | 用途 |
|---|---|---|
| CreateOrderRequest | 非空 items；每个元素非空，递归校验 | HTTP 下单请求体 |
| OrderItemRequest | skuId 为正数，quantity 为正整数，均必填 | 下单明细 |
| OrderDetailRequest | 非空 orderNo，最长64字符 | 将既有路径参数交给 Query |
| CancelOrderRequest | 非空 orderNo，最长64字符 | 将既有路径参数交给 Cmd |
| OrderPageRequest | 默认1页/10条，size 为1～100，状态可选 | 将既有查询参数交给 Query |
| CreatePaymentRequest | 非空 orderNo，渠道缺省 MOCK | HTTP 发起支付请求体 |
| PaymentDetailRequest | 非空 paymentNo，最长64字符 | 将既有路径参数交给 Query |
| MockPaymentSuccessRequest | 非空 paymentNo，最长64字符 | 将既有路径参数交给 Cmd |

支付渠道是本次按 TECH 落地的明确设计选择：目前只支持 MOCK。省略 channel 时使用 MOCK；显式传 null、空白、mock 或其他渠道时拒绝。它不是原 PRD 已枚举所有渠道的结论，后续增加渠道需要同步扩展约定。

EnumValue/EnumValueValidator 在 common/validation 中，以真实枚举名称校验字符串，避免请求字符串允许值与枚举各写一套。null 是否可用由字段自己的 NotNull/NotBlank 决定。

JacksonConfig 禁用 ACCEPT_FLOAT_AS_INT，防止 quantity=1.5 静默变成1。JSON 类型错误与整数溢出统一映射400。Bean Validation 处理嵌套字段错误；业务规则的二次保护在后续领域和应用实现中补齐。

七条路径保持不变：

```text
POST /api/orders
GET  /api/orders/{orderNo}
GET  /api/orders/page
POST /api/orders/{orderNo}/cancel              选修
POST /api/payments
GET  /api/payments/{paymentNo}
POST /api/payments/{paymentNo}/mock-success
```

OrderResponse 的 JSON 字段仍为 orderNo、buyerId、status、amount、items、createdAt；PaymentResponse 仍为 paymentNo、orderNo、amount、status。items 的 Java 元素类型由 OrderItemResponse 改为 OrderItemDTO，保留 skuId、productName、price、quantity、amount 的 JSON 结构。

Java 包名已经变更，源码调用方需使用新 import；这与保持 HTTP/JSON 契约兼容是两个层面。

定位请求对象供内部 Cmd/Query 使用，不把现有 GET 路径改成接收 JSON 请求体。分页的 HTTP Facade 方法仍保留原 page、size、status 三个参数，后续由薄 Facade 封装成 OrderPageRequest 并校验。新定位/分页对象的约束已完成单测，完整 HTTP 连接和验证在第11步。

## 5. 第3步：四个接口

文件都在 application 模块的 `application/facade/cmd` 或 `query` 中。

| 接口 | 方法 | 后续职责 |
|---|---|---|
| OrderCmdFacade | create(CreateOrderRequest) | 买家与商品校验、计价、库存扣减、订单事务及补偿 |
| OrderCmdFacade | cancel(CancelOrderRequest) | 选修取消及回补 |
| OrderQueryFacade | detail(OrderDetailRequest) | 本人订单和成交快照 |
| OrderQueryFacade | page(OrderPageRequest) | 当前买家订单页 |
| PaymentCmdFacade | create(CreatePaymentRequest) | 校验订单、复用 INIT、并发唯一约束 |
| PaymentCmdFacade | mockSuccess(MockPaymentSuccessRequest) | 支付与订单同事务更新、幂等回调 |
| PaymentQueryFacade | detail(PaymentDetailRequest) | 本人订单关联支付单 |

接口返回 Response 或 PageResult，不重复包装 ApiResponse。ApiResponse 由对外 Facade 返回。身份在后续实现中从 UserContext 获取，不把 buyerId/accountId 加到客户端请求中。

```mermaid
flowchart LR
    HTTP[HTTP请求] --> Controller[Controller与VO：第11步]
    Controller --> Facade[Client Facade与实现]
    Facade --> Cmd[CmdFacade：本次定义]
    Facade --> Query[QueryFacade：本次定义]
    Cmd --> Domain[DomainFacade：第4步定义]
    Query --> Domain
```

## 6. 验证与后续学习

执行命令：`mvn -f pay-service/pom.xml clean test`。

2026-12-24 本次验证结果：父工程及七个模块 BUILD SUCCESS，共55项测试，失败0、错误0、跳过0。

| 测试组 | 数量 | 结果 |
|---|---:|---|
| PayEnumTest | 15 | 通过 |
| PayRequestValidationTest | 32 | 通过 |
| PayHttpContractTest | 3 | 通过 |
| PayServiceApplicationTests | 5 | 通过 |

同时检查了旧 Java 包引用残留、领域层 Spring/MyBatis/Web 导入和 `git diff --check`，均未发现问题。仅修改 Pay 范围，未修改原有 TECH.md。按用户要求，代码分为第1步、第2步、第3步三个本地提交；本次不推送远程。

本阶段检查枚举、嵌套请求校验、七条 HTTP 路径及 JSON 字段、实际 Spring MVC 的无效数量/渠道/登录边界。它们不替代完整下单、库存补偿、支付事务和并发幂等验收。

建议回顾顺序：

1. 对照 Order、OrderItem、Payment，解释聚合根和实体的关系。
2. 阅读三个 Enum 和 BizException，解释严格解析与非法状态流转的区别。
3. 阅读 CreateOrderRequest 和 OrderItemRequest，解释容器元素上的 NotNull 与 Valid。
4. 阅读 CreatePaymentRequest，区分默认值和必填校验。
5. 阅读 OrderItemDTO 与两个 Response，解释为何内部扣减编号不进入响应。
6. 阅读四个 Cmd/Query，画出一次下单和一次支付分别经过哪些接口。
7. 运行测试，看合法、非法输入和旧契约保持的断言。

下一阶段为第4步：定义 DomainFacade 与静态 DomainService 方法签名。仓储定义完善、外部能力实现和完整业务代码仍按后续步骤推进。
