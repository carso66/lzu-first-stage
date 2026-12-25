# W3 第4步：领域门面与静态领域服务定义

## 本步完成内容

新增两个领域门面接口和两个静态领域服务定义，沿用第1～3步的 Order、OrderItem、Payment、状态枚举及错误码。

| 文件 | 模块 | 职责 | 第二周参考 |
|---|---|---|---|
| OrderDomainFacade | application/facade/domain | 保存、查询、分页、锁定及条件更新订单聚合 | ProductDomainFacade |
| PaymentDomainFacade | application/facade/domain | 支付创建、查询、当前读及条件更新 | 各聚合 DomainFacade |
| OrderDomainService | domain/service | 买家匹配、成交快照、金额、归属及订单状态规则 | ProductDomainService |
| PaymentDomainService | domain/service | 支付初态、成功处理资格及订单金额匹配 | 静态纯规则服务 |

这些是第4步定义，不是第9步实现。DomainFacade 尚无实现类和 Spring Bean；静态服务方法明确抛 UnsupportedOperationException，防止空方法被误认为校验成功。尚未接入 Facade 的 TODO 业务流程。已有接口行为未变。

## 调用关系

```mermaid
flowchart TD
    Cmd[Cmd：组织一次用例与本地事务] --> OrderFacade[OrderDomainFacade]
    Cmd --> PayFacade[PaymentDomainFacade]
    Cmd --> Rules[静态DomainService：纯规则]
    OrderFacade --> OrderRepo[OrderRepository：第5步完善]
    PayFacade --> PayRepo[PaymentRepository：第5步完善]
    Query[Query：查询当前买家资源] --> OrderFacade
    Query --> PayFacade
```

领域门面内部可调用本聚合静态规则。两个 DomainFacade 不互调，两个 Cmd 也不互调。支付成功涉及订单和支付两种聚合，由 PaymentCmd 在同一本地事务中组织。

## 方法为什么这样定义

- DomainFacade 接受和返回 Domain，不让 Request、Response、VO、PO 进入领域规则。
- 必须存在的订单、支付单由 getBy 方法在第9步实现时统一判空，分别抛5001、5101。
- 尚未创建支付单是正常情况，findByOrderNo 返回 Optional，不能一律报不存在。
- getByOrderNoForUpdate 和支付的 ForUpdate 方法必须在调用方本地事务内使用。统一先锁订单，再锁支付单，不能反向获得锁。
- 普通 find 查询不承诺看到并发事务刚提交的支付单；支付创建判断使用持有订单锁后的当前读。
- updateStatus 带预期原状态和目标状态，返回是否更新一行。false 需要核实状态、判定幂等或冲突，不能直接返回成功。
- assertBuyerEnabled 只核实 BuyerInfo 中的档案及关联关系；它没有账号状态字段。账号实时启用情况仍需第8步 UserAbility 适配真实账号接口检查。
- createItem 按查询所得的名称与单价创建快照。金额乘法、加法和重复数量合并均要在后续实现中检查溢出。
- 支付单为 SUCCESS 时可以进入幂等核实，但还必须检查对应订单是 PAID、订单号和金额一致；FAILED 不能直接成功。

## 本步验证及下一步

2026-12-25 执行 `mvn -f pay-service/pom.xml clean test`，父工程及七个模块 BUILD SUCCESS，55项测试通过，失败0、错误0、跳过0。`git diff --check` 通过。本步不为占位方法编写“断言抛未实现异常”的测试，不把这类测试当作业务正确性证据。

下一步完善两个 Repository 契约、PO、空 Mapper、MyBatis 配置和 schema。第7步实现数据库访问，第9步实现本步定义的真实规则及门面，第10步实现事务、远程库存补偿和并发幂等。

回顾时先看两个 DomainFacade 的输入输出，再对照两个静态 DomainService 的 Javadoc，解释“这条规则需要什么数据、失败是什么码、是否访问数据库”。
