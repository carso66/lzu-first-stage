# W3 第7步：POConverter、聚合仓储实现与测试

## 1. 本次完成了什么

| 文件 | 位置 | 职责 |
|---|---|---|
| OrderPOConverter | infrastructure/db/converter | Order主记录与OrderPO双向转换，明细另行回填 |
| OrderItemPOConverter | 同上 | 完整保存名称、分价、数量、小计、扣减编号和公共字段 |
| PaymentPOConverter | 同上 | 支付单全字段和状态转换 |
| OrderRepositoryImpl | infrastructure/db/repository | 新增完整订单、读取快照、买家分页、锁定查询、条件状态更新 |
| PaymentRepositoryImpl | 同上 | 支付保存、普通/当前读取、条件状态更新 |
| RepositorySupport | 同上 | 新增对象保护、业务号边界、时间/版本初始化、固定锁定子句 |
| PayPOConverterTest | infrastructure/src/test | 无容器转换与异常边界 |
| OrderRepositoryQueryTest | 同上 | 空页不查明细、分页一次批量读、缺失与参数边界 |
| PayRepositoryTests | server/src/test | 真实Spring代理、H2、事务、唯一约束、快照及并发条件更新 |

MapStruct沿用第二周版本1.6.3，Lombok绑定处理器0.2.0。父pom配置编译期处理器，infrastructure引入MapStruct及测试依赖；domain仍无Spring、MyBatis或Web主代码依赖。

第8步远程能力实现、第9步领域门面/规则实现、第10步Cmd/Query及事务、第11步Controller闭环仍待推进。原有HTTP Facade业务方法仍为TODO，不能将本步测试当作完整下单支付验收。

## 2. 你之前问的三个层次，在保存订单时怎样配合

```mermaid
flowchart TD
    Cmd[OrderCmd：第10步组织完整下单] --> Ability[ProductAbility：第8步实际扣库存]
    Cmd --> DF[OrderDomainFacade：第9步实现]
    DF --> RI[domain定义的OrderRepository接口]
    RI --> Impl[本次OrderRepositoryImpl]
    Impl --> CV[本次静态POConverter]
    CV --> PO[OrderPO和OrderItemPO]
    Impl --> Mapper[第5步的两个空Mapper]
    Mapper --> DB[(Pay自己的数据库)]
```

Cmd决定何时保存、事务覆盖什么、远程失败怎样补偿；DomainFacade处理订单聚合的业务入口及不存在等语义；Repository实现解决本库怎么存取。静态DomainService只做规则计算，Converter只搬运并转换数据类型。

仓储内部读主表和明细是同一个订单聚合的持久化还原，不查询User/Product，不编排支付等其他聚合，不写JOIN。后续DomainFacade仍负责业务判空和聚合操作语义。

## 3. Converter怎么读

```java
OrderPO po = OrderPOConverter.INSTANCE.toPO(order);
Order restored = OrderPOConverter.INSTANCE.toDomain(po);
```

INSTANCE通过MapStruct获取编译时生成的实现。实际赋值代码可在infrastructure/target/generated-sources/annotations中查看；不使用Spring注入、反射复制或字符串java表达式。

- 同名字段及继承的id/时间/version由生成代码赋值。
- Order.items不是orders表的字段，转换时明确忽略，由仓储读明细后设置。
- OrderItemPO.orderNo从聚合根取得，不能从客户端或明细里猜测。
- 状态写库为枚举name，读库严格解析。数据库写入未知状态表示数据异常，抛500并保留cause；与客户端枚举输入非法的400区分。
- null对象保持null；纯转换允许null状态，但实际保存入口要求状态存在。
- 历史deductRequestId为null时原样保留，不制造新的库存扣减依据。
- unmappedTargetPolicy=ERROR令新增目标字段未处理时直接编译失败，帮助发现漏字段。

练习：在OrderItem增加一个持久化字段时，应该依次检查领域对象、PO、schema/升级脚本、Converter和字段测试，而不只修改Response。

## 4. save是新增，不是“有ID就更新”

OrderRepositoryImpl.save的顺序：

1. 检查根和明细均未带已有数据库ID，业务号、基本必填和集合存在。
2. 初始化缺失的毫秒时间戳及INITIAL_VERSION，保留调用方已提供的元数据。
3. 转换并插入orders，回填Order.id。
4. 每条明细转换成PO，写入聚合根orderNo，再插入并回填OrderItem.id。
5. 返回同一聚合对象；任何数据库异常原样向外抛，由调用方事务回滚。

支付save同样只新增并回填ID。带已有ID的对象以参数错误拒绝，不能用整对象旧值覆盖现有记录。

金额、数量和状态机的完整业务校验属于第9步；仓储不调用当前尚未实现的静态规则占位方法。历史数据兼容与新的业务合法性是不同边界。

数据库事务回滚不会撤销Java对象内已经回填的ID及时间戳。失败后不要拿同一已变更对象直接再次save，应丢弃失败对象、核实事务结果并重新构造，不能把已有ID当成已提交证明。

## 5. 谁启动事务，MANDATORY是什么意思

本次在save、ForUpdate和updateStatus上使用：

```java
@Transactional(propagation = Propagation.MANDATORY)
```

它表示“必须已经有调用方事务”，不负责启动独立事务。直接从无事务代码调用会抛IllegalTransactionStateException，避免主单自动提交后明细失败，或锁刚获得就释放。

未来由Cmd使用课程约定的@Transactional，或TECH设计的TransactionTemplate来管理用例本地事务。当前集成测试用TransactionTemplate模拟这个调用边界。普通查询不要求强制事务。

事务通过Spring代理生效。通过注入的Repository接口调用，不能手工new仓储后期待注解自动工作。两个save的MANDATORY可以加入同一个调用方事务，因此订单和支付两种聚合能一起回滚；但Pay的事务仍不能回滚Product远程库存。

## 6. 查询、分页和快照

普通详情先读一条orders，再用orderNo读order_item，返回完整Order。没主单时返回Optional.empty，不查明细。

分页先按可信buyerId及可选状态查询orders，按id倒序保持稳定顺序，再取本页所有orderNo执行一次IN查询，将明细按订单号分组。N个订单不是N次明细查询。空页和超出范围页都不查明细，保留真实total并返回空list。

价格和名称只来自Pay已保存的快照。本步不调用Product来刷新历史订单，也不从客户端接收buyerId参与HTTP分页；Repository的buyerId由后续已验证的应用身份传入。

## 7. 为什么状态更新不写Consumer

课程允许Consumer差异更新、语义字段更新和并发条件更新三种形式。订单成交信息本阶段不可编辑，唯一需要修改的是竞争中的状态，所以本次选择第三种形式，不增加可任意篡改快照的通用Consumer入口。

语义上执行：

```sql
UPDATE orders
SET status = ?, updated_at = ?
WHERE order_no = ? AND status = ?;
```

支付同理。恰好影响1行才返回true，其他情况返回false。调用方必须重新核实或回滚，不得把false无条件当成幂等成功。本层只执行传入条件，哪些状态允许变化由第9步规则和第10步用例决定。

唯一索引冲突继续抛DuplicateKeyException，上层不能在已经标记回滚的事务里吞异常继续写；先退出失败事务，再重查或返回409。

## 8. 锁定读取与范围

ForUpdate采用固定FOR UPDATE子句，外部输入只进入参数绑定，不能传入SQL后缀。统一由上层先获取订单锁，再获取支付锁。订单锁读取中的明细也使用当前读，避免在MySQL已有旧快照的事务中读取到缺失明细。

本层要求事务存在，但没有能力证明调用方是否已经按顺序获取另一聚合的锁；此调用纪律需第10步编排和并发测试保证。

8线程测试验证同一个CREATED订单的条件更新只有一个成功，不等于真实MySQL隔离级别、死锁或支付回调幂等已验证。MySQL当前读和并发锁另需实际环境测试。

## 9. 测试与回顾

2026-12-25 执行 `mvn -f pay-service/pom.xml clean test`：父工程及七个模块BUILD SUCCESS，共97项测试，失败0、错误0、跳过0。第6步65项全部回归通过，本步新增13项转换测试、5项仓储查询测试、14项真实仓储测试，共32项。

同时检查了MapStruct生成的实际赋值代码、旧包引用、领域层依赖及差异格式。未发现全对象updateById、字符串java表达式或Spring托管Converter。测试没有连接真实User/Product，没有验证实际MySQL隔离和并发锁。

重点阅读以下测试场景：

- 三个转换器的所有业务字段、继承字段、全部状态、null及数据库坏状态。
- 分页无明细查询、多订单仅一次批量明细查询，真实H2中买家/状态筛选与越界页。
- 保存主单与两条明细后所有ID回填，重新读取保持快照；修改内存对象不会自动改变数据库。
- 第二条明细违反数据库约束后，真实仓储的主单及第一条明细一起回滚。
- 一次调用方事务中的订单、支付两聚合故障一起回滚。
- 无事务写入或锁定读取被拒绝，三个唯一约束继续生效。
- 状态更新不覆盖后来修改的金额字段，重复预期状态更新为false。
- 8线程各自事务同时竞争一次状态变化，恰好一个成功。

建议按“OrderPOConverter → OrderRepositoryImpl.save → 集成测试回滚 → page与Mockito查询次数 → updateStatus与8线程测试”回顾。再对照第6步解释：本地仓储失败会回滚本库，远程Ability失败却需要单独核实和补偿。

本阶段不启动服务或修改现有MySQL数据，不改原有未跟踪TECH.md；提交只包含第7步实现、构建配置、测试和本文。
