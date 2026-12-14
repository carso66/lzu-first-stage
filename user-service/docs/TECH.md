# 【技术方案】第一阶段训练 用户服务 V1.0

## 文档变更日志

| 日期 | 版本 | 改动人 | 内容 |
|---|---|---|---|
| 2026-11-28 | 1.0.0 | 训练项目组 | 初始化 |
| 2026-12-08 | 1.1.0 | 任宇航 | 补充 W1 卖家（Seller）增量交付说明：需求评审结论、卖家注册业务流程图与时序图、实现要点、测试补充、环境启动实测、风险待确认；并修正 §4.1 聚合描述 |

## 1. 术语

| 术语 | 说明 |
|---|---|
| Account | 账号聚合根，承载登录信息、角色、状态 |
| Buyer | 买家聚合根，关联 accountId |
| Seller | 卖家聚合根，关联 accountId |
| Password | 密码值对象，保存 BCrypt hash |
| Token | JWT，登录后签发，后续接口校验 |

## 2. 需求与范围

- 账号：创建、登录、详情、分页、启停、改密（另保留短信验证码示例接口用于演示外部能力防腐隔离）。
- 买家：注册、详情、分页、修改、启停。
- 卖家：注册、详情、分页、修改、启停。
- 鉴权：登录、注册、短信验证码示例放行，其余接口校验 token。
- 不做：地址、会员、RBAC、真实短信渠道、第三方登录。

## 3. 用例

| 角色 | 用例 |
|---|---|
| 买家 | 注册、登录、查看自己、修改资料 |
| 卖家 | 注册、登录、查看自己、修改资料 |
| 运营 | 查账号/买家/卖家、启停账号 |

## 4. 领域模型

### 4.1 聚合划分

| 聚合根 | 内部对象 | 职责 |
|---|---|---|
| Account | AccountInfo（实体）、Password/Phone/UserContext（VO） | 登录、角色、状态、改密 |
| Buyer | BuyerInfo（实体），复用 AccountInfo | 买家资料、合作状态 |
| Seller | SellerInfo（实体），复用 AccountInfo | 卖家资料、店铺名、启停状态 |

### 4.2 关键不变性

- account 全局唯一；phone 唯一。
- 密码只存 BCrypt hash，不存明文。
- 禁用账号不能登录；禁用买家/卖家不能下单/发布。
- Buyer/Seller 必须关联一个已存在 Account。
- 角色只能是 BUYER / SELLER。

### 4.3 状态

- AccountStatus：1 启用、0 禁用。
- Buyer/SellerStatus：1 启用、0 禁用。
- 买家合作状态 cooperationStatus：1 合作中、2 终止。

## 5. 表结构

### account

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键，自增 |
| account | varchar(64) | 登录账号，唯一 |
| password_hash | varchar(100) | BCrypt |
| name | varchar(64) | 名称 |
| phone | varchar(32) | 手机号，唯一 |
| status | tinyint | 1/0 |
| role | varchar(16) | BUYER/SELLER |
| created_at | bigint | 创建时间 |
| updated_at | bigint | 更新时间 |
| version | int | 版本号 |

索引：uk_account(account)、uk_phone(phone)。

### buyer

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| account_id | bigint | 账号 id，唯一 |
| name | varchar(64) | 姓名 |
| phone | varchar(32) | 手机号 |
| status | tinyint | 1/0 |
| cooperation_status | int | 1 合作中/2 终止 |
| created_at / updated_at | bigint | 时间 |
| version | int | 版本号 |

索引：uk_account_id(account_id)。

### seller

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| account_id | bigint | 账号 id，唯一 |
| name | varchar(64) | 姓名 |
| phone | varchar(32) | 手机号 |
| shop_name | varchar(128) | 店铺名 |
| status | tinyint | 1/0 |
| created_at / updated_at | bigint | 时间 |
| version | int | 版本号 |

索引：uk_account_id(account_id)。

## 6. 时序

### 6.1 登录

    Client → AccountFacade.login
      → AccountCmdFacade.login
        → AccountDomainFacade.getByAccount
          → AccountRepository.findByAccount
        → Account.verifyPassword(BCrypt)
        → TokenAbility.issue(UserContext)
      ← LoginResponse(token, accountId, role, name)

### 6.2 注册买家

    Client → BuyerFacade.register
      → BuyerCmdFacade.register（@Transactional）
        → AccountRepository.existsByAccount
        → AccountRepository.save（BCrypt）
        → BuyerRepository.save（accountId）
      ← BuyerResponse

### 6.3 账号/买家详情

    Client（Bearer token）→ TokenInterceptor
      → TokenAbility.parse → UserContextHolder
      → AccountQueryFacade.detail(accountId) → AccountRepository.findById

### 6.4 启停（账号/买家/卖家）

> 账号/买家/卖家共用同一调用链；账号额外校验“只能操作本人账号”。各层对 `null` 状态做兜底，统一返回 `STATUS_INVALID`。

```mermaid
sequenceDiagram
    actor Client as 调用方
    participant Ctrl as XxxController
    participant Facade as XxxFacadeImpl
    participant Cmd as XxxCmdFacadeImpl
    participant Domain as XxxDomainFacadeImpl
    participant Repo as XxxRepositoryImpl

    Client->>Ctrl: PUT /api/{xxx}/{id}/status
    Note over Ctrl: @Valid 校验 status 非空 → 400
    Ctrl->>Facade: updateStatus(id, request)
    Facade->>Cmd: updateStatus(id, request.status)
    Cmd->>Cmd: UserStatusEnum.from(status)
    alt status 为 null 或非法值
        Cmd-->>Ctrl: BizException(STATUS_INVALID)
        Ctrl-->>Client: 400 状态值非法
    else status 合法（ENABLED / DISABLED）
        Cmd->>Domain: updateStatus(id, userStatus)
        Note over Domain: null 兜底校验 → STATUS_INVALID
        Domain->>Repo: findById(id)（更新前判存在）
        alt 记录不存在
            Repo-->>Domain: Optional.empty()
            Domain-->>Ctrl: BizException(*_NOT_FOUND)
            Ctrl-->>Client: 404 资源不存在
        else 记录存在
            Domain->>Repo: updateStatus(id, userStatus)
            Note over Repo: null 兜底校验 → STATUS_INVALID
            Repo-->>Domain: 更新成功
            Domain-->>Cmd: void
            Cmd-->>Facade: void
            Facade-->>Ctrl: ApiResponse.success
            Ctrl-->>Client: 200
        end
    end
```

## 7. 接口设计

### 账号

| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| POST | /api/accounts/create | 创建账号 | 是 |
| POST | /api/accounts/login | 密码登录 | 否 |
| POST | /api/accounts/sms-code | 发送短信验证码（infrastructure-port 外部调用降级示例） | 否 |
| GET | /api/accounts/{accountId} | 账号详情 | 是 |
| GET | /api/accounts/page | 账号分页 | 是 |
| PUT | /api/accounts/{accountId}/status | 启停 | 是 |
| PUT | /api/accounts/{accountId}/password | 改密 | 是 |

### 买家 / 卖家

| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| POST | /api/buyers/register | 注册买家 | 否 |
| GET | /api/buyers/{buyerId} | 买家详情 | 是 |
| GET | /api/buyers/page | 买家分页 | 是 |
| PUT | /api/buyers/{buyerId} | 修改买家 | 是 |
| PUT | /api/buyers/{buyerId}/status | 启停买家 | 是 |
| POST | /api/sellers/register | 注册卖家 | 否 |
| GET | /api/sellers/{sellerId} | 卖家详情 | 是 |
| GET | /api/sellers/page | 卖家分页 | 是 |
| PUT | /api/sellers/{sellerId} | 修改卖家 | 是 |
| PUT | /api/sellers/{sellerId}/status | 启停卖家 | 是 |

## 8. 关键方案

### 8.1 密码

- BCryptPasswordEncoder（strength 10）。
- 领域层只依赖 PasswordAbility 接口；实现放 infrastructure-port/ability/password。
- 不返回密码 hash；日志不打印密码。

### 8.2 Token

- JWT HS256；claims：accountId、userId、role、name、exp。
- 本地密钥在 bootstrap-local.yml 中配置。dev 从 Nacos 或部署环境传入，至少 32 字节。
- TokenAbility 接口在 domain/ability/token；JwtTokenAbilityImpl 实现在 infrastructure-port/ability/token。
- TokenInterceptor 拦截 `/api/**` 并校验 Authorization: Bearer；白名单：登录（`/api/accounts/login`）、短信验证码（`/api/accounts/sms-code`）、买家注册（`/api/buyers/register`）、卖家注册（`/api/sellers/register`）；健康检查、Swagger、H2 console 不在 `/api/**` 下默认放行。
- UserContext 是 account 值对象；UserContextHolder 使用 ThreadLocal，afterCompletion 清理。

### 8.3 事务

- 注册买家/卖家：Account 与 Buyer/Seller 同一事务；用 @Transactional。
- 账号已存在先查一次，DB 唯一索引兜底。
- 不做分布式事务；本服务只有一个库。

### 8.4 唯一性

- account.account 唯一索引；account.phone 唯一索引。
- buyer.account_id / seller.account_id 唯一索引。
- 捕获 DuplicateKeyException 转 409。

### 8.5 Nacos

- local 默认关闭注册，联调时用 `LOCAL_NACOS_DISCOVERY_ENABLED=true` 接入本机 Nacos。
- dev 注册到内部 Nacos。启动时先加载 resources 中的教学配置，再读取 Nacos 同名 Data ID 进行覆盖。
- 无网关；接口直连 8081。

## 9. 错误码

| code | 说明 |
|---|---|
| 0 | 成功 |
| 400 | 参数错误 |
| 401 | 未登录/token 无效/账号密码错误 |
| 403 | 账号/买家/卖家禁用 |
| 404 | 资源不存在 |
| 409 | 账号/手机号/买家/卖家已存在、状态冲突 |
| 500 | 系统异常 |
| 1001 | 账号已存在 |
| 1002 | 登录失败 |
| 1003 | 账号禁用 |
| 1004 | 手机号已存在 |
| 1008 | 状态值非法 |
| 1012 | 账号或手机号已存在 |
| 2001 | 买家不存在 |
| 3001 | 卖家不存在 |
| 3002 | 卖家已禁用 |

## 10. 测试

- 单元：PasswordAbility、TokenAbility、AccountDomainService。
- 集成：注册买家（账号+买家落库）、登录成功/失败、token 拦截、分页。
- 覆盖率：第一阶段目标行 70%/分支 50%，收口 80%/60%。
- 一条命令：mvn test。

## 11. 发布与回滚

- local 使用 H2，dev 使用内部 MySQL。启用参数见 [环境配置与启动](../../tools/README.md)。
- 初始化脚本：src/main/resources/schema.sql。
- 回滚：只加不删；表结构变更向后兼容；代码回滚到上一 tag。
- 观察：启动日志、/actuator/health、登录接口。

## 12. 工作量

| 项 | 人日 |
|---|---|
| 账号接口 + 登录 + token | 2 |
| 买家接口 + 注册事务 | 1.5 |
| 卖家接口 | 1.5 |
| 测试 + 文档 | 1 |
| 合计 | 6 |

## 13. 代码结构（已初始化）

    user-service
    ├── user-service-client       client/facade + client/domain/request|response
    ├── user-service-common       common/domain/dto|response|constants、enums、exception、util
    ├── user-service-domain       aggregate(root/entity/valueobject/repository)、service、ability
    ├── user-service-application  controller、facade(cmd/query/domain/impl)、converter、ability、config
    ├── user-service-infrastructure PO/Mapper/RepositoryImpl、MapStruct POConverter（静态 INSTANCE）
    ├── user-service-infrastructure-port ability/password(BCrypt)、ability/token(JWT)、rpc/sms(外部短信代理)
    └── user-service-server       启动类 + bootstrap.yml、bootstrap-local.yml、bootstrap-dev.yml + schema.sql

## 14. 第一周作业边界

- 已给：账号 + 买家的全部接口定义；登录、短信验证码（`infrastructure-port` 外部调用降级示例）、注册买家、修改/启停买家（`Consumer` 局部更新）、账号与买家详情查询（`GET /api/accounts/{accountId}`、`GET /api/buyers/{buyerId}`）的实现示例；`SellerDomainService`、`SellerController`、`SellerFacadeImpl`；JWT、BCrypt、token 拦截器。
- 待补：
  - 账号：改密、分页、启停的完整实现（部分已给骨架）。
  - 买家：分页的完整实现。
  - 卖家：`SellerRepositoryImpl`、`SellerDomainFacadeImpl`、`SellerCmdFacadeImpl`、`SellerQueryFacadeImpl` 完整实现。
  - 对应分层单测与集成测试。
- 验收：Swagger/curl 可完成登录 → 查账号详情 → 注册买家 → 查买家详情 → 注册卖家 → 查卖家详情。

## 15. W1 用户域设计

### 15.1 需求评审结论（卖家注册）

| # | 问题 | 结论 |
|---|---|---|
| 1 | 卖家与账号是什么关系？ | 卖家必须关联一个 `role=SELLER` 的账号，两者 1:1 |
| 2 | 同一账号或手机号重复注册如何表现？ | 拒绝注册并返回 **409**，不产生脏数据 |
| 3 | 账号写入成功、卖家写失败，能否只留账号？ | **不能**，两表必须同事务回滚 |
| 4 | 本周不做什么？ | 地址、会员、复杂 RBAC、真实短信渠道、第三方登录、分布式事务 |

### 15.2 业务流程图（卖家注册）

> 面向业务视角，不写类名与 SQL；每个判断都有“是/否”出口和明确失败终点。

```mermaid
flowchart TD
    A["提交注册信息<br/>账号 / 密码 / 姓名 / 手机号 / 店铺名"] --> B{"必填校验通过？"}
    B -- "否" --> C["400 参数错误<br/>不写任何表"]
    B -- "是" --> D{"账号已存在？"}
    D -- "是" --> E["409 账号已存在<br/>不写任何表"]
    D -- "否" --> F["创建 SELLER 角色账号<br/>（密码 BCrypt）"]
    F --> G["创建卖家档案<br/>（关联新账号 id）"]
    G --> H{"两次写入都成功？"}
    H -- "是" --> I["注册成功<br/>返回卖家详情（手机号脱敏）"]
    H -- "否" --> J["账号回滚<br/>两表均无新记录，返回 5xx"]
    F -. "手机号唯一索引冲突" .-> L["409 账号或手机号已存在<br/>事务回滚"]
```

### 15.3 技术时序图（卖家注册）

> §6 已给出登录、注册买家、详情三条时序，此处只补卖家注册；其余卖家接口均为单表操作，不单独画图。

```mermaid
sequenceDiagram
    actor Client as 调用方
    participant Ctrl as SellerController
    participant Facade as SellerFacadeImpl
    participant Cmd as SellerCmdFacadeImpl
    participant Acc as AccountDomainFacade
    participant AccRepo as AccountRepository
    participant Sell as SellerDomainFacade
    participant SellRepo as SellerRepository

    Client->>Ctrl: POST /api/sellers/register
    Note over Ctrl: @Valid 校验失败直接 400
    Ctrl->>Facade: register(request)
    Facade->>Cmd: register(request)
    Note over Cmd,SellRepo: @Transactional 本地事务边界（§8.3）：account + seller 同事务
    Cmd->>Acc: getByAccount(account)
    Acc->>AccRepo: findByAccount(account)
    AccRepo-->>Acc: Optional<Account>
    Acc-->>Cmd: Account / null
    alt 账号已存在
        Cmd-->>Ctrl: BizException(ACCOUNT_EXISTS)
        Ctrl-->>Client: GlobalExceptionHandler 返回 409
    else 账号可用
        Cmd->>Acc: create(account)  // role=SELLER，password=BCrypt
        Acc->>AccRepo: save(account)
        alt account / phone 唯一索引冲突
            AccRepo-->>Acc: DuplicateKeyException
            Acc-->>Cmd: DuplicateKeyException
            Note over Cmd,SellRepo: 本地事务回滚，account 与 seller 均无记录
            Cmd-->>Ctrl: 异常透传
            Ctrl-->>Client: GlobalExceptionHandler 返回 409（账号或手机号已存在）
        else 账号写入成功
            AccRepo-->>Acc: savedAccount（含自增 id）
            Acc-->>Cmd: savedAccount
            Cmd->>Sell: create(SellerDomainService.create(savedAccount, ...))
            Sell->>SellRepo: save(seller)
            alt 卖家写入成功
                SellRepo-->>Sell: savedSeller
                Sell-->>Cmd: savedSeller
                Cmd-->>Ctrl: SellerResponse（手机号脱敏）
                Ctrl-->>Client: 200 ApiResponse
            else 卖家写入抛出 RuntimeException
                SellRepo-->>Sell: RuntimeException
                Note over Cmd,SellRepo: 触发本地事务回滚，account 与 seller 均无记录
                Sell-->>Cmd: RuntimeException
                Cmd-->>Ctrl: 异常透传
                Ctrl-->>Client: GlobalExceptionHandler 返回 500
            end
        end
    end
```

### 15.4 卖家实现要点

| 主题 | 要点 | 关联章节 |
|---|---|---|
| 聚合复用 | `Seller` = `SellerInfo` + 复用同一份 `AccountInfo`，`seller` 表不冗余账号字段 | §4.1 |
| 账号回填 | 详情 `getById` 单条回填；分页 `enrichList` + `accountRepository.findByIds` 一次性批量回填，避免 N+1 | §4.1 |
| 局部更新 | `update` 走 `Repository.update(id, Consumer)`，深拷贝 before/after 后逐字段比较，只 `UPDATE` 变化字段，无变化不落库 | §14 |
| 状态校验 | `UserStatusEnum.from` 非法值抛 `STATUS_INVALID`；`updateStatus` 各层先做 null 兜底，再 `getById` 判存在 | §9 |
| 分页查询 | `LIKE name/phone/shop_name` + `status` 等值 + `ORDER BY id DESC` | §7 |
| 索引理由 | `uk_seller_account(account_id)` 保证 1:1 且可按账号查；`status` 不建单列索引（区分度低、回表成本高） | §5 |
| 对象转换 | `SellerConverter` / `SellerPOConverter` 静态 `INSTANCE`，`@AfterMapping` 负责手机号脱敏与 `status` 枚举转 code | §13 |
| 事务回滚验证 | 集成测试 `SellerRegisterRollbackIntegrationTest` 验证卖家失败时账号无残留；`SellerCmdFacadeImplTest` 的“卖家失败后账号仍在”是 Mockito 无事务代理的预期，两者不矛盾 | §8.3、§10 |

### 15.5 卖家测试补充

| 层级 | 测试类 | 覆盖点 |
|---|---|---|
| Converter | `SellerPOConverterTest` | PO ↔ Domain 双向、null 分支 |
| DomainService | `SellerDomainServiceTest` | 默认启用并复用 `AccountInfo`、只改非空字段、禁用抛 `SELLER_DISABLED` |
| Repository | `SellerRepositoryImplTest` | 只写变化字段、无变化不更新、不存在抛 `SELLER_NOT_FOUND`、`updateStatus` 只改状态且 null 拒绝、带 id 新增被拒 |
| Facade 编排 | `SellerCmdFacadeImplTest`（7 例）、`SellerDomainFacadeImplTest`（4 例） | 注册顺序、账号已存在、卖家失败传递、局部更新、状态校验（含 null）、分页批量回填 |
| 集成 | `SellerRegisterRollbackIntegrationTest` | 卖家写入失败时账号表无残留 |

通用四层策略、断言红线与运行命令见 §10；当前全量 `mvn -f user-service/pom.xml test` 为 BUILD SUCCESS。

### 15.6 环境启动与验收记录

配置口径见 §11：`local`（默认）= H2 内存 + Nacos 关闭；`dev` = 内网 MySQL + Nacos；`test-lz` = 由 Nacos 下发配置。本机推荐 `local` 零依赖启动。

| 检查项 | 结果 |
|---|---|
| JDK / Maven | Java 21.0.13、Maven 3.8.7 |
| 构建 | `mvn ... -DskipTests clean package` 成功，产出 60 MB jar |
| 启动 | `local` profile，H2 内存库，8081 端口，5.4 秒 |
| `/actuator/health`、`/v3/api-docs` | 200、200 |
| Swagger UI `/swagger-ui.html` | 302 → `/swagger-ui/index.html` |
| 注册买家 / 登录 / 带 Token 查详情 | 200 / 200 / 200 |
| 无 Token 查详情 / 重复注册 | 401 / 409 |
| 注册卖家（同事务建 account + seller） | 200 |
| 全量测试 | BUILD SUCCESS（18.9 秒） |

```bash
# 构建并启动（local，H2 内存库）
mvn -f user-service/pom.xml -DskipTests clean package
java -jar user-service/user-service-server/target/user-service-server-1.0.0-SNAPSHOT.jar

# 卖家注册（免鉴权）
curl -i -X POST http://localhost:8081/api/sellers/register \
  -H 'Content-Type: application/json' \
  -d '{"account":"seller01","password":"123456","name":"李四","phone":"13800000002","shopName":"兰州优选旗舰店"}'

# 登录拿 token 后查询详情（手机号脱敏）
curl -s http://localhost:8081/api/sellers/1 -H "Authorization: Bearer <data.token>"
```

排障要点：

1. Nacos 未启动时不要用 `dev` / `test-lz`，走默认 `local`。
2. `nacos/user-service.yml` 的 MySQL 是 `mysql-0.mysql.lanzhou-test-mid...` 内网域名，本机不可解析，一律用 H2。
3. 本机 MySQL `root@localhost` 为 `auth_socket` 认证，需 `sudo mysql`；建议用 `course/db/docker-compose.yml` 起独立实例。
4. 8081 被占用时先 `ss -ltnp | grep 8081`。
5. 排障三步：定位最底层 `Caused by:` → 核对 profile / 端口 / JDK → 提问附命令与报错原文。

### 15.7 风险与待确认

| # | 位置 | 现象 | 建议 |
|---|---|---|---|
| 1 | `SellerCmdFacadeImpl.register` | 只预检 account，未预检 phone，重复手机号依赖唯一索引返回 409 | 可接受；如要精确提示可补 `getByPhone` 预检 |
| 2 | `SellerRepositoryImpl.update` / `updateStatus` | 用 `updateById` 传部分字段，依赖 MyBatis-Plus 默认 null 不更新策略 | - |
| 3 | `update` / `updateStatus` | 未按 `version` 做条件更新 | 并发丢失风险 |
| 4 | `SellerDomainService.assertEnabled` | 当前无生产调用点 | 按需在 `update` / `updateStatus` 前补断言 |
