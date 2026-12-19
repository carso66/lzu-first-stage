# 第一阶段后端训练 · 用户服务（user-service）

Java 21 + Spring Boot 3.2.12 + Spring Cloud 2023.0.3 + Spring Cloud Alibaba 2023.0.3.2 + MyBatis-Plus 3.5.7。  
已剥离 xyboot / bigbang basic 组件；保留 DDD 模块、Facade、Repository、Converter、Token 拦截器的结构。

> 文档：[PRD](docs/PRD.md) · [技术方案](docs/TECH.md) · [课程课件](../course/lessons/01-用户域.md)

## 1. 启动

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export PATH=$JAVA_HOME/bin:$PATH
mvn -f user-service/pom.xml -DskipTests clean package
java -jar user-service/user-service-server/target/user-service-server-1.0.0-SNAPSHOT.jar
```

默认 `local` 使用内存 H2。可以切换到独立 H2 与本机 Nacos，`dev` 使用内部 MySQL 与 Nacos。详见 [环境配置与启动](../tools/README.md)。

- Swagger：http://localhost:8081/swagger-ui.html（登录后复制 `data.token`，点击右上角 **Authorize** 直接粘贴裸 Token，无需手写 `Bearer ` 前缀）
- H2 Console：http://localhost:8081/h2-console
- Health：http://localhost:8081/actuator/health

## 2. 模块

| 模块 | 放什么 |
|---|---|
| user-service-client | client/facade + client/domain/request、response |
| user-service-common | common/domain/dto、domain/response、domain/constants、enums、exception、util（含 ResponseUtil） |
| user-service-domain | domain/aggregate（root/entity/valueobject/repository）、domain/service、domain/ability（token/password/sms）；Buyer/Seller 复用 AccountInfo |
| user-service-application | application/controller、facade（cmd/query/domain/impl）、converter、config、ability（provider） |
| user-service-infrastructure | PO、Mapper、RepositoryImpl、MapStruct POConverter |
| user-service-infrastructure-port | ability/token（JWT）、ability/password（BCrypt）、rpc/sms（外部短信代理示例） |
| user-service-server | 启动类、bootstrap.yml、bootstrap-local/dev.yml、schema.sql |

聚合关系：`Account` 持有 `AccountInfo`；`Buyer`/`Seller` 持有 `BuyerInfo`/`SellerInfo` + 同一个 `AccountInfo` 实体。查询买家/卖家时由 DomainFacade 把账号信息回填，避免复制账号字段。

Converter 使用 `INSTANCE = Mappers.getMapper(...)` 静态引入，不做 Spring 注入；异常统一由 `UserServiceErrorCode` 枚举定义，分页/短信/认证等魔法值已收敛到常量类。`ApiResponse` 只承载数据，构造统一走 `ResponseUtil`；`UserContext` 是 account 值对象，`UserContextHolder` 负责 ThreadLocal。

## 3. 接口

### 账号

| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| POST | /api/accounts/create | 创建账号 | 是 |
| POST | /api/accounts/login | 登录 | 否 |
| POST | /api/accounts/sms-code | 发送短信验证码（infrastructure-port 外部调用降级示例） | 否 |
| GET | /api/accounts/{accountId} | 账号详情（已示例） | 是 |
| GET | /api/accounts/page | 账号分页 | 是 |
| PUT | /api/accounts/{accountId}/status | 启停 | 是 |
| PUT | /api/accounts/{accountId}/password | 改密 | 是 |

### 买家 / 卖家

| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| POST | /api/buyers/register | 注册买家 | 否 |
| GET | /api/buyers/{buyerId} | 买家详情（已示例） | 是 |
| GET | /api/buyers/page | 买家分页 | 是 |
| PUT | /api/buyers/{buyerId} | 修改买家 | 是 |
| PUT | /api/buyers/{buyerId}/status | 启停买家 | 是 |
| POST | /api/sellers/register | 注册卖家 | 否 |
| GET | /api/sellers/{sellerId} | 卖家详情 | 是 |
| GET | /api/sellers/page | 卖家分页 | 是 |
| PUT | /api/sellers/{sellerId} | 修改卖家 | 是 |
| PUT | /api/sellers/{sellerId}/status | 启停卖家 | 是 |

## 4. 已给 / 第一周作业

### 已给（可直接参考）

- client 下 AccountFacade、BuyerFacade、SellerFacade 全部接口定义。
- 账号/买家的 Request/Response。
- 登录（`AccountCmdFacadeImpl.login`）、注册买家（`BuyerCmdFacadeImpl.register`）、修改/启停买家（`BuyerCmdFacadeImpl.update/updateStatus`，示范 `Consumer` 局部字段更新）、账号与买家详情查询（`AccountQueryFacadeImpl.detail`、`BuyerQueryFacadeImpl.detail`）的关键实现。
- `SellerDomainService`（`create`、`assertEnabled`、`updateProfile`）领域规则示例、`SellerController` 与 `SellerFacadeImpl` 入口透传。
- TokenAbility（JWT 实现）、PasswordAbility（BCrypt 实现）、SmsProxy（`infrastructure-port` 外部 HTTP 调用降级示例）、TokenInterceptor。
- Account/Buyer 的 PO、Mapper、RepositoryImpl、Converter。
- H2 启动 + schema.sql + Swagger（含 `OpenApiConfig` 全局 Bearer JWT 鉴权、免鉴权白名单标识与中文接口/字段注解）。

### 第一周作业实现清单（已完成，2026-12-13）

| 文件 | 已实现内容 |
|---|---|
| `AccountCmdFacadeImpl` | `changePassword`、`updateStatus` |
| `AccountQueryFacadeImpl` | `page` |
| `BuyerQueryFacadeImpl` | `page` |
| `SellerDomainFacadeImpl` | `create`/`getById`/`getByAccountId`/`update`/`updateStatus`/`page`（含 `AccountInfo` 回填） |
| `SellerRepositoryImpl` | `findById`/`findByAccountId`/`page`/`save`/`update`/`updateStatus` |
| `SellerCmdFacadeImpl` | `register`/`update`/`updateStatus` |
| `SellerQueryFacadeImpl` | `detail`/`page` |
| 单测 | 补齐账号改密/启停、分页、卖家分层单测及 HTTP/事务回滚集成测试 |

2026-12-14 补充：买卖家修改姓名、手机号时，同事务同步关联账号；省略/空白字段保留原值，手机号冲突时两表修改一起回滚。

最近本地验证：30 个测试类、112 个用例全部通过（失败 0、错误 0、跳过 0）。
详细验证范围见 [TECH 第 10 节](docs/TECH.md#10-测试与验收)。接口链路由自动化 HTTP 测试执行，Swagger/curl 可按下列验收要求演示。

### 作业验收

- 登录 → 查账号详情 → 注册买家 → 查买家详情 → 注册卖家 → 查卖家详情，全链路 curl 通。
- 卖家注册要同时创建 account（role=SELLER）和 seller，同一事务。
- 重复账号/手机号返回 409；无 token 返回 401；禁用账号 403。
- `mvn test` 通过。

## 5. 测试

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export PATH=$JAVA_HOME/bin:$PATH
mvn -f user-service/pom.xml clean test
```

在 IDEA 中，可打开测试类，点击类名或 `@Test` 方法旁的绿色箭头选择 Run / Debug。
集成测试会自动启动随机端口和 H2 测试库，无需先手动启动服务。

分层测试（按模块与包路径放置，可直接对照学习）：

| 模块 | 测试 | 覆盖 |
|---|---|---|
| common | UserStatusEnumTest | 状态枚举正常解析与非法值抛 `BizException` |
| domain | AccountDomainServiceTest | 登录成功/密码错误/禁用/账号去空格 |
| domain | BuyerDomainServiceTest | 买家创建默认值 |
| domain | SellerDomainServiceTest | 创建默认值、资料修改、禁用校验 |
| application | AccountConverterTest | 账号 DTO/Response 映射、null 分支与手机号脱敏 |
| application | BuyerConverterTest | 买家 DTO/Response 映射、null 分支与手机号脱敏 |
| application | AccountCmdFacadeImplTest、AccountDomainFacadeImplTest | 登录、改密 hash、原密码错误不写库、启停与非法状态 |
| application | AccountQueryFacadeImplTest、BuyerQueryFacadeImplTest、SellerQueryFacadeImplTest | 详情、分页转换、脱敏、空页及分页信息 |
| application | SellerCmdFacadeImplTest、SellerDomainFacadeImplTest | 注册角色与流程、修改/启停、账号信息回填、不存在记录 |
| application | SellerConverterTest | 对外字段转换、枚举及手机号脱敏 |
| infrastructure | AccountPOConverterTest | `Account` ↔ `AccountPO` 双向转换与 null 分支 |
| infrastructure | BuyerRepositoryImplTest | `Consumer` 局部更新只写变化字段、无变更不触发更新（Mockito） |
| infrastructure | SellerRepositoryImplTest、SellerPOConverterTest | 查询、新增回填、局部更新、启停及存储字段转换 |
| infrastructure-port | JwtTokenAbilityImplTest | 签发/解析 |
| infrastructure-port | BCryptPasswordAbilityImplTest | 加密/校验 |
| server | UserServiceApplicationTests | 核心 Facade/Ability Bean 装配与 Token 签发解析闭环 |
| server | BuyerRegisterIntegrationTest | 注册 → 登录 → 详情查询全链路（H2 真实落库） |
| server | SmsCodeIntegrationTest | 短信验证码外部调用/降级 |
| server | SellerRegisterIntegrationTest、Week1AcceptanceTest | 卖家注册、第一周完整 HTTP 链路、分页/改密/启停及失败场景 |
| server | SellerRegistrationRollbackTest | 卖家写入失败时账号回滚、无残留及重新注册 |
| server | ProfileSynchronizationIntegrationTest | 买卖家与账号姓名/手机号同步、部分更新、唯一索引冲突时两表回滚 |

## 6. curl 示例

```bash
# 注册买家
curl -X POST http://localhost:8081/api/buyers/register \
  -H 'Content-Type: application/json' \
  -d '{"account":"buyer01","password":"123456","name":"张三","phone":"13800000001"}'

# 登录
curl -X POST http://localhost:8081/api/accounts/login \
  -H 'Content-Type: application/json' \
  -d '{"account":"buyer01","password":"123456"}'

# 查询买家详情（替换 buyerId 与 token）
curl http://localhost:8081/api/buyers/1 \
  -H 'Authorization: Bearer <token>'
```

## 7. 说明

- 包名使用 com.xingyun.training.user，避免和生产 user-service 冲突。
- 生产版的 xyboot、bigbang basic、foco、RocketMQ、XXL-Job 已移除；MapStruct 保留用于 converter，静态 `INSTANCE` 使用。
- 第一阶段不引 MQ/Job/分布式锁/Seata；支付域用本地事务 + 补偿。
- 每周五从学员 PR 中选 1–2 个合入 main；下周从 main 拉分支，复用已合并的接口。
