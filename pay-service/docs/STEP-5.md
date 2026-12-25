# W3 第5步：仓储契约、PO、空 Mapper 与数据表

## 1. 本次文件与职责

| 文件/目录 | 模块 | 完成内容 |
|---|---|---|
| domain/aggregate/order/repository/OrderRepository | domain | 从旧 repository 包迁移，定义完整订单保存、读取、买家分页、锁定和条件状态更新 |
| domain/aggregate/payment/repository/PaymentRepository | domain | 定义支付单查询、当前读、保存和条件状态更新 |
| infrastructure/db/entity/OrderPO | infrastructure | 对应 orders 表的一行，没有明细集合 |
| infrastructure/db/entity/OrderItemPO | infrastructure | 对应 order_item，含 orderNo 和 deductRequestId |
| infrastructure/db/entity/PaymentPO | infrastructure | 对应 payment，订单号及支付号受唯一索引保护 |
| infrastructure/db/mapper 的三个 Mapper | infrastructure | 继承 BaseMapper，保持空接口，每个只访问一张表 |
| infrastructure/config/MybatisPlusConfig | infrastructure | 显式扫描 Mapper，注册 MySQL 分页拦截器，支持本地 H2 MySQL 模式 |
| Pay 父 pom、infrastructure/pom | Maven | 沿用第二周 MyBatis-Plus 3.5.7，领域层不引入持久化依赖 |
| server/resources/schema.sql | server | 全新/可丢弃库建表增加 deduct_request_id 列，保留已有索引 |
| server/resources/db/upgrade/V20261225_01__add_order_item_deduct_request_id.sql | server | 手工增量加列，保留旧数据，不包含 DROP TABLE |
| PayPersistenceDefinitionTests、PaySchemaUpgradeTests | server test | 真实 H2 验证映射、索引、条件更新、分页、事务和增量脚本 |

定义与第二周 ProductPO、SkuPO、空 Mapper 和 MybatisPlusConfig 一致。RepositoryImpl 和 POConverter 留在第7步；本步未实现真实下单、支付、库存补偿或锁定业务流程。

## 2. 三种对象的关系

```mermaid
flowchart LR
    Domain[Order：完整领域聚合] --> Repo[OrderRepository：领域接口]
    Repo -.第7步实现.-> Impl[OrderRepositoryImpl]
    Impl --> Converter[POConverter：第7步]
    Converter --> Main[OrderPO：orders一行]
    Converter --> Item[OrderItemPO：order_item一行]
    Main --> MainMapper[OrderMapper]
    Item --> ItemMapper[OrderItemMapper]
```

Order.items 是领域聚合内部的关系。数据库每条明细必须有 order_no，因此 OrderItemPO 额外保存 orderNo，由后续仓储保存聚合时填入。PO 不继承领域对象，也不向 application/domain 泄露。

金额为 Long 分，时间为 Long 毫秒。领域状态为枚举，PO 状态为数据库字符串，由第7步转换器严格转换。主键使用数据库自增，并由 BaseMapper 回填到 PO；第7步还要回填到领域聚合。

## 3. 仓储契约重点

| 场景 | 约定 |
|---|---|
| 单对象不存在 | Repository 返回 Optional.empty，由第9步 DomainFacade 转为对应业务错误 |
| 没有订单记录 | 分页对象和列表均非 null，空页不执行无意义的明细批量查询 |
| 读取完整订单 | 单表查询主订单及其明细后组装，不写 JOIN，不从 Product 查实时价格 |
| 保存订单 | 主订单与全部明细新增必须处于调用方 Cmd 的同一本地事务中 |
| 状态更新 | 条件必须含业务号和预期原状态，只修改状态和更新时间 |
| 更新结果 | boolean 代表恰好更新一行；false 时需核实当前状态、判冲突或回滚 |
| 支付重复创建 | 订单锁后当前读取支付单，INIT 复用，唯一索引最后兜底 |
| 锁顺序 | 任何支付创建、回调及选修取消统一先锁 orders，再锁 payment |
| 唯一冲突 | 不能在已失败或标记回滚的事务内吞异常继续保存；退出后重查或返回409 |

ForUpdate 目前只是契约。第7步使用单表 BaseMapper 查询和受控的锁定子句实现，必须由实际数据库事务保持锁；本步测试不宣称验证了 H2/MySQL 并发锁行为。

## 4. 表结构与升级

保留：

- uk_orders_no(order_no)
- uk_payment_no(payment_no)
- uk_payment_order(order_no)
- idx_orders_buyer_status(buyer_id, status)
- idx_order_item_order(order_no)

order_item 新增 `deduct_request_id VARCHAR(128) NULL`。基础方案按同一明细的稳定编号调用 Product 扣减和回补；新版下单创建规则必须保证该编号合法且非空。

允许列为空是为了兼容历史数据，不表示新版订单可以遗漏编号。旧明细无法推导当时不存在的幂等记录，不生成新编号冒充旧编号，也不能直接用新编号调用回补。

### 已有 MySQL 数据库

增量脚本不是自动迁移机制，本项目没有引入 Flyway。只在确认版本、备份和目标库后手工执行一次；应用发布前设置 `spring.sql.init.mode=never`，避免自动运行含 DROP TABLE 的 schema.sql。

执行前可在目标库检查：

```sql
SELECT COLUMN_NAME, DATA_TYPE, IS_NULLABLE
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'order_item'
  AND COLUMN_NAME = 'deduct_request_id';
```

没有此列时才执行增量脚本；已经存在时不要重复运行 ALTER。脚本保留全部旧记录，旧编号为 NULL。升级脚本本次只在独立内存 H2 的 MySQL 兼容模式实测，实际 MySQL 执行与并发验证另行进行。本次没有连接或修改任何现有业务数据库。

### 新建本地 H2

schema.sql 是完整初始化脚本，可由默认本地配置在启动时执行。内存库重启可能丢失数据；它不是共享业务库迁移脚本。

## 5. 测试边界

执行 `mvn -f pay-service/pom.xml clean test`，回归前三步/第四步测试，新增：

2026-12-25 实测结果：父工程及七个模块 BUILD SUCCESS，共65项测试，失败0、错误0、跳过0。其中原有50项枚举/Client测试、5项HTTP与上下文测试，新增9项持久化定义测试和1项升级脚本测试。旧仓储包引用检查、领域主代码无Spring/MyBatis依赖检查及差异格式检查均通过。

| 测试内容 | 实际验证 |
|---|---|
| 三个 PO 读写 | 数据库自增、驼峰/下划线映射、金额/时间 Long、初态与版本默认值 |
| 明细快照 | 商品名称、单价、数量、小计、订单归属和扣减编号实际保存 |
| 三个唯一约束 | 重复订单号、重复支付号、同订单第二张支付单被数据库拒绝 |
| 条件更新 | 第一次匹配影响1行，同一预期原状态重放影响0行 |
| 分页插件 | 真实总数、第二页条数和买家过滤正确 |
| 本地事务能力 | 故障注入后主订单和明细插入一起回滚 |
| 增量脚本 | 旧主键、快照和金额保留；未知编号仍为NULL；新列可写 |

本地回滚测试使用 TransactionTemplate 直接验证同一数据源上的 Mapper；它不是第10步 Cmd 事务已经完成的证据。条件更新测试同样不是支付回调幂等用例已完成的证据。完整规则、仓储、并发及三服务验收继续按第7～11步推进。

## 6. 回顾顺序

1. 对照 Order 和 OrderPO，解释为什么 PO 没有 items。
2. 对照 OrderItem 和 OrderItemPO，解释 orderNo 的来源。
3. 阅读两个 Repository，解释 Optional、ForUpdate 和 expectedStatus。
4. 对照 PO 字段和 schema 列名，理解 TableName、TableId 及自动映射。
5. 运行持久化定义测试，看唯一索引、分页与条件更新的真实返回结果。
6. 阅读增量脚本，解释为什么旧扣减编号保持 NULL。

本步提交不包含原有未跟踪 TECH.md。下一步为第6步外部能力接口，随后进入第7步仓储实现。
