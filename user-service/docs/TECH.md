# 【技术方案】第一阶段训练 用户服务 V1.0

## 文档变更日志

| 日期 | 版本 | 改动人   | 内容                                 |
|---|---|-------|------------------------------------|
| 2026-11-28 | 1.0.0 | 训练项目组 | 初始化                                |
| 2026-12-09 | 1.1.0 | 郑楚鑫   | S1 需求评审：补需求边界四对齐、卖家注册业务流程图、卖家注册时序图 |
| 2026-12-16 | 1.2.0 | 训练项目组 | 登录上下文身份语义修正：`userId` 更名为 `identityId`，按账号角色解析买家 id / 卖家 id 写入 Token（一个账号仅一个身份） |
| 2026-12-16 | 1.2.1 | 训练项目组 | `UserContext.role` 改为 user-service-common 的 `UserTypeEnum` 枚举，JWT role claim 按枚举名称存取 |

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
- 卖家：注册 （同一事务）、详情、分页、修改、启停。
- 鉴权：登录、注册、短信验证码示例放行，其余接口校验 token。
- 不做：地址、会员、RBAC、真实短信渠道、第三方登录。

## 3. 用例

| 角色 | 用例 |
|---|---|
| 买家 | 注册、登录、查看自己、修改资料 |
| 卖家 | 注册、登录、查看自己、修改资料 |
| 运营 | 查账号/买家/卖家、启停账号 |

卖家注册业务流程图
```mermaid
flowchart TD
    A["卖家提交注册信息<br/>账号 / 手机号 / 密码 / 店铺名"] --> B{"必填项与格式校验通过?"}
    B -->|"否"| C["提示参数非法<br/>拒绝注册，无写入"]
    B -->|"是"| D{"账号已被使用?"}
    D -->|"是"| E["提示账号冲突<br/>拒绝注册，无写入"]
    D -->|"否"| F{"手机号已被使用?"}
    F -->|"是"| G["提示手机号冲突<br/>拒绝注册，无写入"]
    F -->|"否"| H["创建卖家账号并创建卖家档案"]
    H --> I{"两项写入全部成功?"}
    I -->|"是"| J["注册成功<br/>卖家可登录查看档案"]
    I -->|"否"| K["注册失败<br/>两项均未新增，原子回滚"]
```

## 4. 领域模型

### 4.1 聚合划分

| 聚合根 | 内部对象 | 职责 |
|---|---|---|
| Account | Password（VO） | 登录、角色、状态、改密 |
| Buyer | 无（基础字段） | 买家资料、合作状态 |
| Seller | 无（基础字段） | 卖家资料、店铺名 |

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
        → 按 account.role 解析身份：BUYER → BuyerDomainFacade.getByAccountId → buyerId；SELLER → SellerDomainFacade.getByAccountId → sellerId
        → TokenAbility.issue(UserContext)
      ← LoginResponse(token, accountId, identityId, role, name)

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

### 6.4 注册卖家

    Client → SellerFacade.register
      → SellerCmdFacade.register（@Transactional）
        → AccountDomainFacade.getByAccount（查到 Account ≠ null 则抛 ACCOUNT_EXISTS）
        → AccountDomainFacade.getByPhone（查到 Account ≠ null 则抛 PHONE_EXISTS）
        → AccountDomainFacade.create（BCrypt, role=SELLER）
          → AccountRepository.save
        → SellerDomainService.create（组装 Seller，复用 AccountInfo，shopName）
        → SellerDomainFacade.create
          → SellerRepository.save（accountId）
      ← SellerResponse（手机号已脱敏）

```mermaid
sequenceDiagram
    autonumber
    actor C as 卖家调用方
    participant SC as SellerController
    participant SF as SellerFacadeImpl
    participant CF as SellerCmdFacadeImpl
    participant AD as AccountDomainFacade
    participant SD as SellerDomainFacade
    participant DS as SellerDomainService
    participant AR as AccountRepository
    participant SR as SellerRepository

    C->>SC: POST /api/sellers/register（免鉴权）
    SC->>SC: @Valid 校验参数
    Note over SC,CF: BizException 沿调用链上抛，由 @RestControllerAdvice 统一转 400/401/403/404/409/500

    alt 参数不合法
        SC-->>C: 400 {"code":400}
    else 参数合法
        SC->>SF: register(RegisterSellerRequest)
        SF->>CF: register(request)

        Note over CF,SR: @Transactional 事务开启（REQUIRED，account 与 seller 同一事务）

        CF->>AD: getByAccount(account)
        AD->>AR: findByAccount(account)
        Note over AR: SQL: SELECT * FROM account WHERE account = ?
        alt 账号已存在
            CF-->>C: 409 {"code":1001}
        else 账号可用
            CF->>AD: getByPhone(phone)
            AD->>AR: findByPhone(phone)
            Note over AR: SQL: SELECT * FROM account WHERE phone = ?
            alt 手机号已存在
                CF-->>C: 409 {"code":1004}
            else 双查通过
                CF->>CF: PasswordAbility.encode(明文) → $2a$10$...
                Note over CF: 明文密码到此为止，之后全链路只有 hash
                CF->>AD: create(account, role=SELLER)
                AD->>AR: save(account)
                Note over AR: SQL: INSERT INTO account(...)
                AR-->>CF: savedAccount(accountId 已回填)
                CF->>DS: create(savedAccount, name, phone, shopName)
                DS-->>CF: Seller(复用 AccountInfo)
                CF->>SD: create(seller)
                SD->>SR: save(seller)
                Note over SR: SQL: INSERT INTO seller(account_id, ...)
                SR-->>SD: savedSeller(id 已回填)
                alt 写入失败
                    Note over CF,SR: 事务回滚：account 与 seller 均无新增记录
                    CF-->>C: 500 {"code":500}
                else 写入成功
                    Note over CF,SR: 事务提交（两表各 1 行）
                    CF-->>SF: SellerResponse
                    SF-->>SC: ApiResponse.success
                    SC-->>C: 200 {"code":0}
                end
            end
        end
    end
```
卖家详细
```mermaid
sequenceDiagram
    autonumber
    actor C as 调用方
    participant SC as SellerController
    participant SF as SellerFacadeImpl
    participant QF as SellerQueryFacadeImpl
    participant SD as SellerDomainFacade
    participant SR as SellerRepository
    participant AR as AccountRepository

    C->>SC: GET /api/sellers/{sellerId}（Bearer Token）
    Note over SC: TokenInterceptor 解析 Bearer 并写入 UserContextHolder

    alt 无 Token 或 Token 失效
        SC-->>C: 401 {"code":401}
    else 已登录
        SC->>SF: detail(sellerId)
        SF->>QF: detail(sellerId)
        QF->>SD: getById(sellerId)
        SD->>SR: findById(sellerId)
        Note over SR: SQL: SELECT * FROM seller WHERE id = ?
        alt 卖家不存在
            SD-->>C: 404 {"code":3001}
        else 卖家存在
            SD->>AR: findById(accountId)
            Note over AR: SQL: SELECT * FROM account WHERE id = ?
            Note over SD: enrich：把 AccountInfo 挂回 Seller
            SD-->>QF: Seller(账号字段已回填)
            QF->>QF: SellerConverter（手机号脱敏）
            QF-->>SC: SellerResponse
            SC-->>C: 200 {"code":0}
        end
    end
```
卖家分页
```mermaid
sequenceDiagram
autonumber
actor C as 调用方
participant SC as SellerController
participant SF as SellerFacadeImpl
participant QF as SellerQueryFacadeImpl
participant SD as SellerDomainFacade
participant SR as SellerRepository
participant AR as AccountRepository

    C->>SC: GET /api/sellers/page?page=1&size=10
    Note over SC: TokenInterceptor → UserContextHolder

    alt size 越界（>MAX_SIZE 100）或 status 非法
        SC-->>C: 400 {"code":400}
    else 参数合法
        SC->>SF: page(page, size, keyword, status)
        SF->>QF: page(page, size, keyword, status)
        QF->>SD: page(page, size, keyword, status)
        SD->>SR: page(page, size, keyword, status)
        Note over SR: SQL: SELECT COUNT(*) + SELECT ... LIMIT ?（固定 2 次）
        SR-->>SD: PageResult<Seller>(total=N，仅含 account_id)
        Note over SD,AR: 防 N+1：收集去重 accountId，一次批量查
        SD->>AR: findByIds([1,2,3,...])
        Note over AR: SQL: SELECT * FROM account WHERE id IN (...)
        AR-->>SD: List<Account>
        SD->>SD: 转 Map<Long,AccountInfo> 逐条回填
        SD-->>QF: PageResult<Seller>(已补齐)
        QF->>QF: 逐条 SellerConverter 脱敏
        QF-->>SC: PageResult<SellerResponse>
        SC-->>C: 200 {"code":0}
        Note over SD,AR: 总计 2 次分页 SQL + 1 次 IN 查询，禁止逐条查 account
    end
```
修改卖家资料

```mermaid
sequenceDiagram
    autonumber
    actor C as 调用方
    participant SC as SellerController
    participant SF as SellerFacadeImpl
    participant CF as SellerCmdFacadeImpl
    participant SD as SellerDomainFacade
    participant DS as SellerDomainService
    participant SR as SellerRepository

    C->>SC: PUT /api/sellers/{sellerId}（Bearer Token）
    Note over SC: TokenInterceptor → UserContextHolder

    alt 参数不合法
        SC-->>C: 400 {"code":400}
    else 参数合法
        SC->>SF: update(sellerId, UpdateSellerRequest)
        SF->>CF: update(sellerId, request)
        CF->>SD: update(id, s -> SellerDomainService.updateProfile(s, name, phone, shopName))
        SD->>SR: update(id, consumer)
        Note over SR: SQL: SELECT * FROM seller WHERE id = ?（取 before）
        alt 卖家不存在
            SR-->>C: 404 {"code":3001}
        else 卖家存在
            SR->>SR: before 深拷贝为 after，consumer 只改非空字段
            SR->>SR: 逐字段 diff（name / phone / shopName）
            alt 无字段变化
                Note over SR: 不执行 UPDATE，避免空 SQL
            else 有字段变化
                Note over SR: SQL: UPDATE seller SET 变化的列 WHERE id = ?
            end
            SR-->>SD: void
            SD-->>CF: void
            CF->>SD: getById(id) 回查最新值
            SD->>SR: findById(id)
            SR-->>SD: Seller
            SD->>SD: enrich AccountInfo 回填
            Note over CF,SR: 只改单表单条，不加 @Transactional
            SD-->>CF: Seller
            CF->>CF: SellerConverter 脱敏
            CF-->>SC: SellerResponse
            SC-->>C: 200 {"code":0}

        end
    end
```

卖家启停

```mermaid
sequenceDiagram
    autonumber
    actor C as 调用方
    participant SC as SellerController
    participant SF as SellerFacadeImpl
    participant CF as SellerCmdFacadeImpl
    participant SD as SellerDomainFacade
    participant SR as SellerRepository

    C->>SC: PUT /api/sellers/{sellerId}/status {"status":0}
    Note over SC: TokenInterceptor → UserContextHolder
    SC->>SF: updateStatus(sellerId, UpdateSellerStatusRequest)
    SF->>CF: updateStatus(sellerId, status)
    CF->>CF: UserStatusEnum.from(status)

    alt status 不是 0 / 1
        CF-->>C: 400 {"code":1008}
    else status 合法
        CF->>SD: updateStatus(sellerId, status)
        SD->>SR: findById(sellerId)（先确认存在）
        Note over SR: SQL: SELECT * FROM seller WHERE id = ?
        alt 卖家不存在
            SD-->>C: 404 {"code":3001}
        else 卖家存在
            SD->>SR: updateStatus(sellerId, status)
            Note over SR: SQL: UPDATE seller SET status = ? WHERE id = ?
            SD-->>CF: void
            CF-->>SC: void
            SC-->>C: 200 {"code":0}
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

- 一个账号只有一个身份（`BUYER` 或 `SELLER`）：`subject = accountId`，`identityId` 为对应身份 id（买家 id 或卖家 id），`role` 标明身份类型；
- `role` 在服务内部与 token 解析后均为 user-service-common 的 `UserTypeEnum` 枚举，JWT 中按其名称序列化；product 侧不直接依赖该枚举，而是在自身 common 定义同名镜像枚举；
- JWT HS256；claims：accountId(subject)、identityId、role、name、exp。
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
| 2001 | 买家不存在 |
| 3001 | 卖家不存在 |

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
