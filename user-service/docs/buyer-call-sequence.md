# user-service 买家（Buyer）逐层调用时序

> 代码基准：当前仓库 `user-service`。
> HTTP 入口：`user-service-application/.../controller/BuyerController.java`。
>
> 注意：`BuyerFacade` 定义在 `user-service-client` 并标注 `@FeignClient`，是**跨服务调用契约**；在 user-service 进程内没有注册 Feign 代理，`BuyerController` 注入的实际 Bean 是 `user-service-application` 中的 `BuyerFacadeImpl`。
>
> 买家聚合根 `Buyer` 由 `BuyerInfo`（买家自己的字段）和复用的 `AccountInfo`（账号信息）组成；注册买家会**同一事务**写入 `account` 和 `buyer` 两张表，查询买家时会从 `account` 表回填完整 `AccountInfo`。

## 1. 分层总览

| 顺序 | 层 | 类 / 接口 | 职责 |
|---|---|---|---|
| 1 | Controller | `BuyerController` | HTTP 路由、`@Valid` 校验、VO → Request、Response → VO、`ResponseUtil.success` 包装 |
| 2 | 对外契约 | `BuyerFacade`（client 模块） | 买家对外接口定义 |
| 3 | 应用门面 | `BuyerFacadeImpl` | 接收 Request，分派给命令/查询门面，包装 `ApiResponse` |
| 4 | 应用服务 | `BuyerCmdFacadeImpl` / `BuyerQueryFacadeImpl` | 写操作 / 读操作流程；命令侧跨聚合调用 `AccountDomainFacade` 与 `BuyerDomainFacade` |
| 5 | 领域门面 | `BuyerDomainFacadeImpl` | 买家聚合编排；单条查询用 `AccountRepository.findById` 回填 `AccountInfo`，分页用 `findByIds` 批量回填避免 N+1 |
| 6 | 领域规则 | `BuyerDomainService`（静态方法） | `create`、`assertEnabled`、`updateProfile` |
| 7 | 领域模型 | `Buyer`、`BuyerInfo`、`AccountInfo` | 买家聚合根、实体、复用的账号信息 |
| 8 | 领域能力端口 | `PasswordAbility` | 注册时对密码 BCrypt 加密 |
| 9 | 仓储端口 | `BuyerRepository`、`AccountRepository`（domain 模块） | 按聚合读写持久化 |
| 10 | 仓储实现 | `BuyerRepositoryImpl`、`AccountRepositoryImpl` + `BuyerPOConverter`、`AccountPOConverter` | 实现仓储端口：PO ↔ Domain，调用 Mapper |
| 11 | 持久化 | `BuyerMapper`、`BuyerPO`、`buyer` 表；`AccountMapper`、`AccountPO`、`account` 表 | MyBatis-Plus 执行 SQL，H2（local）/ MySQL |
| 12 | 能力实现 | `BCryptPasswordAbilityImpl`（经 `PasswordAbilityProvider` 选取） | 在 infrastructure-port 实现领域端口 |
| 横切 | 鉴权 / 事务 / 异常 | `TokenInterceptor`、`UserContextHolder`、`@Transactional`、`GlobalExceptionHandler` | Bearer token 解析、注册事务、异常转 `ApiResponse` |

```text
BuyerController
  └─ BuyerFacade（client 接口）/ BuyerFacadeImpl（业务实现）
       ├─ BuyerCmdFacadeImpl ── 写：register / update / updateStatus
       │    ├─ AccountDomainFacadeImpl ── AccountRepositoryImpl ── AccountMapper ── account 表（查重、创建账号）
       │    ├─ PasswordAbilityProvider ── BCryptPasswordAbilityImpl
       │    ├─ BuyerDomainService（create / updateProfile）
       │    └─ BuyerDomainFacadeImpl ── BuyerRepositoryImpl ── BuyerMapper ── buyer 表
       │                              └─ AccountRepositoryImpl ── AccountMapper ── account 表（回填 AccountInfo）
       └─ BuyerQueryFacadeImpl ── 读：detail / page
            └─ BuyerDomainFacadeImpl ── BuyerRepositoryImpl ── BuyerMapper ── buyer 表
                                      └─ AccountRepositoryImpl ── AccountMapper ── account 表（回填 AccountInfo）
```

## 2. 鉴权说明

`WebMvcConfig` 把 `TokenInterceptor` 注册到 `/api/**` 并放行 `POST /api/buyers/register`，因此：

- `register` 免鉴权；
- `detail`、`page`、`update`、`updateStatus` 需带 `Authorization: Bearer <token>`，`TokenInterceptor` 解析 token 后把 `UserContext` 写入 `UserContextHolder`，请求结束清理 ThreadLocal。

> 与账号的启停/改密不同，`BuyerFacadeImpl` 当前**没有**做“仅本人操作”校验，也没有角色校验：任何携带有效 token 的请求都可以按 `buyerId` 查询、修改或启停买家。这是示例简化，后续按需补充权限校验。

## 3. 接口与当前实现状态

| 接口 | Controller 方法 | Facade 分派 | 应用服务 | 当前状态 |
|---|---|---|---|---|
| `POST /api/buyers/register` | `register` | `BuyerCmdFacade.register` | `BuyerCmdFacadeImpl.register`（`@Transactional`） | 已实现 |
| `GET /api/buyers/{buyerId}` | `detail` | `BuyerQueryFacade.detail` | `BuyerQueryFacadeImpl.detail` | 已实现 |
| `GET /api/buyers/page` | `page` | `BuyerQueryFacade.page` | `BuyerQueryFacadeImpl.page` | 已实现 |
| `PUT /api/buyers/{buyerId}` | `update` | `BuyerCmdFacade.update` | `BuyerCmdFacadeImpl.update` | 已实现 |
| `PUT /api/buyers/{buyerId}/status` | `updateStatus` | `BuyerCmdFacade.updateStatus` | `BuyerCmdFacadeImpl.updateStatus` | 已实现 |

## 4. 各接口时序图

### 4.1 注册买家 `POST /api/buyers/register`（免鉴权，同一事务）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as BuyerController
    participant F as BuyerFacadeImpl
    participant Cmd as BuyerCmdFacadeImpl
    participant ADF as AccountDomainFacadeImpl
    participant AR as AccountRepositoryImpl
    participant AM as AccountMapper
    participant Pwd as BCryptPasswordAbilityImpl
    participant BDS as BuyerDomainService
    participant BDF as BuyerDomainFacadeImpl
    participant BR as BuyerRepositoryImpl
    participant BM as BuyerMapper
    participant DB as 数据库

    C->>Ctl: POST /api/buyers/register<br/>{account, password, name, phone}
    Note over Ctl: /register 在拦截器白名单中，免鉴权
    Ctl->>Ctl: BuyerRequestConverter.toRequest(vo)
    Ctl->>F: register(RegisterBuyerRequest)
    F->>Cmd: register(request)
    Note over Cmd: @Transactional 开启事务
    Cmd->>ADF: getByAccount(request.account)
    ADF->>AR: findByAccount(account)
    AR->>AM: selectOne(account = ?)
    AM->>DB: SELECT * FROM account WHERE account = ?
    DB-->>AM: AccountPO 或 null
    AM-->>AR: AccountPO 或 null
    AR->>AR: AccountPOConverter.toDomain(po)
    AR-->>ADF: Optional«Account»
    ADF-->>Cmd: Account 或 null
    alt 账号已存在
        Cmd-->>F: 抛 BizException(ACCOUNT_EXISTS)
    else 账号不存在
        Cmd->>Cmd: new Account，组装 AccountInfo<br/>account、name、phone、status=ENABLED、role=BUYER
        Cmd->>Pwd: passwordAbilityProvider.getDefault().encode(password)
        Pwd-->>Cmd: BCrypt hash
        Cmd->>Cmd: Password.of(hash) 写入 AccountInfo
        Cmd->>ADF: create(account)
        ADF->>AR: save(account)
        AR->>AR: AccountPOConverter.toPO(account)
        AR->>AM: insert(AccountPO)
        AM->>DB: INSERT INTO account ...
        DB-->>AM: 自增主键
        AM-->>AR: 影响行数，po.id 已回填
        AR->>AR: 回填 account.id / accountInfo.accountId / 时间 / version
        AR-->>ADF: Account
        ADF-->>Cmd: savedAccount
        Cmd->>BDS: create(savedAccount, name, phone)
        BDS-->>Cmd: Buyer<br/>复用 savedAccount.accountInfo<br/>buyerInfo 设置 name/phone/status=ENABLED/cooperationStatus=合作中
        Cmd->>BDF: create(buyer)
        BDF->>BR: save(buyer)
        BR->>BR: BuyerPOConverter.toPO(buyer)
        BR->>BM: insert(BuyerPO)
        BM->>DB: INSERT INTO buyer ...
        DB-->>BM: 自增主键
        BM-->>BR: 影响行数，po.id 已回填
        BR->>BR: 回填 buyer.id / buyerInfo.buyerId / 时间 / version
        BR-->>BDF: Buyer
        BDF-->>Cmd: savedBuyer
        Cmd->>Cmd: BuyerConverter.toResponse(savedBuyer)<br/>手机号脱敏
        Cmd-->>F: BuyerResponse
        F-->>Ctl: ApiResponse.success(BuyerResponse)
        Ctl->>Ctl: BuyerVOConverter.toVO(data)
        Ctl-->>C: ApiResponse«BuyerResponseVO»
        Note over Cmd: 方法返回，事务提交（account + buyer 一起成功）
    end
    Note over Cmd,DB: 任一步抛异常则事务回滚；account 手机号唯一索引冲突（DuplicateKeyException）由 GlobalExceptionHandler 转为 409
```

### 4.2 查询买家详情 `GET /api/buyers/{buyerId}`（需 token）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant TI as TokenInterceptor
    participant TH as UserContextHolder
    participant Ctl as BuyerController
    participant F as BuyerFacadeImpl
    participant Q as BuyerQueryFacadeImpl
    participant BDF as BuyerDomainFacadeImpl
    participant BR as BuyerRepositoryImpl
    participant BM as BuyerMapper
    participant AR as AccountRepositoryImpl
    participant AM as AccountMapper
    participant DB as 数据库

    C->>TI: GET /api/buyers/{buyerId}<br/>Authorization: Bearer xxx
    TI->>TI: tokenAbilityProvider.getDefault().parse(token)
    TI->>TH: set(userContext)
    TI->>Ctl: preHandle 返回 true
    Ctl->>F: detail(buyerId)
    F->>Q: detail(buyerId)
    Q->>BDF: getById(buyerId)
    BDF->>BR: findById(buyerId)
    BR->>BM: selectById(id)
    BM->>DB: SELECT * FROM buyer WHERE id = ?
    DB-->>BM: BuyerPO 或 null
    BM-->>BR: BuyerPO
    BR->>BR: BuyerPOConverter.toDomain(po)
    BR-->>BDF: Optional«Buyer»
    alt 买家不存在
        BDF-->>Q: 抛 BizException(BUYER_NOT_FOUND)
    else 买家存在
        BDF->>BDF: enrich(buyer)，取 buyer.accountInfo.accountId
        BDF->>AR: findById(accountId)
        AR->>AM: selectById(accountId)
        AM->>DB: SELECT * FROM account WHERE id = ?
        DB-->>AM: AccountPO
        AM-->>AR: AccountPO
        AR->>AR: AccountPOConverter.toDomain(po)
        AR-->>BDF: Optional«Account»
        BDF->>BDF: 把 Account.accountInfo 挂回 buyer.accountInfo
        BDF-->>Q: Buyer（含完整 AccountInfo）
        Q->>Q: BuyerConverter.toResponse(buyer)<br/>phone 脱敏、status 转 code、name 取 buyerInfo
        Q-->>F: BuyerResponse
        F-->>Ctl: ApiResponse.success(BuyerResponse)
        Ctl->>Ctl: BuyerVOConverter.toVO(data)
        Ctl-->>C: ApiResponse«BuyerResponseVO»
    end
    Note over TI: 请求结束 afterCompletion 清理 ThreadLocal
```

### 4.3 分页查询 `GET /api/buyers/page`（需 token）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant TI as TokenInterceptor
    participant Ctl as BuyerController
    participant F as BuyerFacadeImpl
    participant Q as BuyerQueryFacadeImpl
    participant BDF as BuyerDomainFacadeImpl
    participant BR as BuyerRepositoryImpl
    participant BM as BuyerMapper
    participant AR as AccountRepositoryImpl
    participant AM as AccountMapper
    participant DB as 数据库

    C->>TI: GET /api/buyers/page?page=1&size=10&keyword=&status=
    TI->>TI: 解析 Bearer token 并写入 UserContextHolder
    TI->>Ctl: 放行
    Ctl->>F: page(page, size, keyword, status)
    F->>Q: page(page, size, keyword, status)
    Q->>BDF: page(page, size, keyword, status)
    BDF->>BR: page(page, size, keyword, status)
    BR->>BR: LambdaQueryWrapper：<br/>keyword 模糊匹配 name / phone<br/>status 精确匹配，id 倒序
    BR->>BM: selectPage(new Page(page, size), wrapper)
    BM->>DB: SELECT ... FROM buyer WHERE ... LIMIT ...
    DB-->>BM: Page«BuyerPO»
    BM-->>BR: Page«BuyerPO»
    BR->>BR: BuyerPOConverter.toDomain 逐条转换
    BR-->>BDF: PageResult«Buyer»
    BDF->>BDF: enrichList(list)<br/>收集不重复 accountId
    alt 有账号 id
        BDF->>AR: findByIds(accountIds)
        AR->>AM: selectBatchIds(ids)
        AM->>DB: SELECT * FROM account WHERE id IN (...)
        DB-->>AM: List«AccountPO»
        AM-->>AR: List«AccountPO»
        AR->>AR: AccountPOConverter.toDomain 逐条转换
        AR-->>BDF: List«Account»
        BDF->>BDF: 构建 Map«accountId, AccountInfo»，逐个回填 buyer.accountInfo
    end
    BDF-->>Q: PageResult«Buyer»
    Q->>Q: BuyerConverter.toResponse 逐条转换
    Q-->>F: PageResult«BuyerResponse»
    F-->>Ctl: ApiResponse.success(PageResult«BuyerResponse»)
    Ctl->>Ctl: toVOPage → BuyerVOConverter.toVO 逐条转换
    Ctl-->>C: ApiResponse«PageResult«BuyerResponseVO»»
```

### 4.4 修改买家资料 `PUT /api/buyers/{buyerId}`（需 token）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant TI as TokenInterceptor
    participant Ctl as BuyerController
    participant F as BuyerFacadeImpl
    participant Cmd as BuyerCmdFacadeImpl
    participant BDF as BuyerDomainFacadeImpl
    participant BR as BuyerRepositoryImpl
    participant BM as BuyerMapper
    participant BDS as BuyerDomainService
    participant AR as AccountRepositoryImpl
    participant AM as AccountMapper
    participant DB as 数据库

    C->>TI: PUT /api/buyers/{buyerId}<br/>{name, phone, cooperationStatus}
    TI->>TI: 解析 token → UserContextHolder
    TI->>Ctl: 放行
    Ctl->>Ctl: BuyerRequestConverter.toRequest(vo)
    Ctl->>F: update(buyerId, UpdateBuyerRequest)
    F->>Cmd: update(buyerId, request)
    Cmd->>BDF: update(buyerId, consumer)<br/>consumer 内调用 BuyerDomainService.updateProfile(...)
    BDF->>BR: update(buyerId, consumer)
    BR->>BR: findById(buyerId)
    BR->>BM: selectById(id)
    BM->>DB: SELECT * FROM buyer WHERE id = ?
    DB-->>BM: BuyerPO 或 null
    BM-->>BR: BuyerPO
    BR->>BR: BuyerPOConverter.toDomain(po)<br/>为空则抛 BUYER_NOT_FOUND
    BR->>BR: 深拷贝 after = toDomain(toPO(before))
    BR->>BDS: consumer.accept(after) → updateProfile(buyer, name, phone, cooperationStatus)
    Note over BDS: name/phone 非空才修改<br/>cooperationStatus 非空时用 CooperationStatusEnum.from 校验后写入
    BDS-->>BR: after 已按需修改（非法合作状态抛 COOPERATION_STATUS_INVALID）
    BR->>BR: 对比 before / after 的 name、phone、cooperationStatus、status<br/>只填变化字段，无变化直接返回
    BR->>BM: updateById(变化字段 + id + updatedAt)
    BM->>DB: UPDATE buyer SET ... WHERE id = ?
    DB-->>BM: 影响行数
    BM-->>BR: 影响行数
    BR-->>BDF: void
    BDF-->>Cmd: void
    Cmd->>BDF: getById(buyerId)
    Note over Cmd,BDF: 重新查询买家，并回填 AccountInfo（同 4.2 的 findById + enrich）
    BDF->>BR: findById(buyerId)
    BR->>BM: selectById(id)
    BM->>DB: SELECT * FROM buyer WHERE id = ?
    DB-->>BM: BuyerPO
    BM-->>BR: BuyerPO
    BR-->>BDF: Buyer
    BDF->>AR: findById(accountId)
    AR->>AM: selectById(accountId)
    AM->>DB: SELECT * FROM account WHERE id = ?
    DB-->>AM: AccountPO
    AM-->>AR: AccountPO
    AR-->>BDF: Account
    BDF-->>Cmd: Buyer（更新后）
    Cmd->>Cmd: BuyerConverter.toResponse(buyer)
    Cmd-->>F: BuyerResponse
    F-->>Ctl: ApiResponse.success(BuyerResponse)
    Ctl->>Ctl: BuyerVOConverter.toVO(data)
    Ctl-->>C: ApiResponse«BuyerResponseVO»
```

### 4.5 启停买家 `PUT /api/buyers/{buyerId}/status`（需 token）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant TI as TokenInterceptor
    participant Ctl as BuyerController
    participant F as BuyerFacadeImpl
    participant Cmd as BuyerCmdFacadeImpl
    participant BDF as BuyerDomainFacadeImpl
    participant BR as BuyerRepositoryImpl
    participant BM as BuyerMapper
    participant AR as AccountRepositoryImpl
    participant AM as AccountMapper
    participant DB as 数据库

    C->>TI: PUT /api/buyers/{buyerId}/status<br/>{status}
    TI->>TI: 解析 token → UserContextHolder
    TI->>Ctl: 放行
    Ctl->>Ctl: BuyerRequestConverter.toRequest(vo) → UpdateStatusRequest
    Ctl->>F: updateStatus(buyerId, UpdateStatusRequest)
    F->>Cmd: updateStatus(buyerId, request.status)
    Cmd->>Cmd: UserStatusEnum.from(status)
    Note over Cmd: null → STATUS_INVALID<br/>未知状态码 → STATUS_INVALID
    Cmd->>BDF: updateStatus(buyerId, userStatus)
    BDF->>BDF: getById(buyerId)
    BDF->>BR: findById(buyerId)
    BR->>BM: selectById(id)
    BM->>DB: SELECT * FROM buyer WHERE id = ?
    DB-->>BM: BuyerPO 或 null
    BM-->>BR: BuyerPO
    BR-->>BDF: Optional«Buyer»
    BDF->>BDF: 不存在抛 BUYER_NOT_FOUND
    BDF->>AR: enrich → findById(accountId)
    AR->>AM: selectById(accountId)
    AM->>DB: SELECT * FROM account WHERE id = ?
    DB-->>AM: AccountPO
    AM-->>AR: AccountPO
    AR-->>BDF: Account
    BDF->>BR: updateStatus(id, userStatus)
    BR->>BR: new BuyerPO，只填 id / status / updatedAt
    BR->>BM: updateById(po)
    BM->>DB: UPDATE buyer SET status=?, updated_at=? WHERE id=?
    DB-->>BM: 影响行数
    BM-->>BR: 影响行数
    BR-->>BDF: void
    BDF-->>Cmd: void
    Cmd-->>F: void
    F-->>Ctl: ApiResponse.success()
    Ctl-->>C: ApiResponse«Void»
```

## 5. 返回路径与关键说明

- **成功返回**：`BuyerPO` →（`BuyerPOConverter`）领域 `Buyer` →（`BuyerConverter`）`BuyerResponse`（`phone` 脱敏、`status` 转 code、`name` 取 `buyerInfo.name`、`accountId` 取 `accountInfo.accountId`）→ `BuyerFacadeImpl` 用 `ResponseUtil.success` 包装 → `BuyerController` 用 `BuyerVOConverter` 转成 VO。
- **注册事务**：`BuyerCmdFacadeImpl.register` 标注 `@Transactional`，先 `INSERT account` 再 `INSERT buyer`（`buyer.account_id` 取自刚保存账号的 id）；任一步失败整体回滚。
- **查重回填**：注册前只显式查了 `account` 账号是否重复；手机号唯一性由 `account` 表的 `uk_account_phone` 索引兜底，冲突时抛 `DuplicateKeyException`，由 `GlobalExceptionHandler` 返回 409。
- **聚合回填**：`Buyer` 只有买家字段和 `accountId`；详情和分页查询时 `BuyerDomainFacadeImpl` 通过 `AccountRepository` 查 `account` 表把完整 `AccountInfo` 挂回聚合（分页使用 `findByIds` 批量查询）。
- **异常**：`BUYER_NOT_FOUND` → 404，`ACCOUNT_EXISTS` / `DUPLICATE_ACCOUNT_OR_PHONE` → 409，`STATUS_INVALID` / `COOPERATION_STATUS_INVALID` / 参数校验失败 → 400。
- **局部更新**：`BuyerRepositoryImpl.update` 先深拷贝再按字段 diff 写回；`updateStatus` 只写 `status`/`updated_at`，不整对象覆盖。
- **注意**：`PUT /api/buyers/{buyerId}` 只修改 `buyer` 表的 `name`/`phone`/`cooperationStatus`，不会同步修改 `account` 表的手机号；`account` 表只在注册时通过 `AccountDomainFacade` 创建。
