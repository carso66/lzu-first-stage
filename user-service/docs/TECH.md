# 【技术方案】第一阶段训练 用户服务 V1.0

## 文档变更日志

| 日期 | 版本 | 改动人 | 内容 |
|---|---|---|---|
| 2026-11-28 | 1.0.0 | 训练项目组 | 初始化 |
| 2026-12-19 | 1.0.1 | 项目成员 | 补全账号时序、账号分页/启停/改密方案说明 |
| 2026-12-20 | 1.0.2 | 项目成员 | 补全买家时序（注册、详情、分页、修改、启停）与买家方案说明，校正买家聚合与实现状态描述 |
| 2026-12-20 | 1.0.3 | 项目成员 | 实现买家分页（BuyerQueryFacadeImpl.page）并补充单元/集成测试，更新买家实现状态 |
| 2026-12-20 | 1.0.4 | 项目成员 | 补充卖家业务流程、目标时序（注册、详情、分页、修改、启停）与卖家方案说明，标注卖家分层实现待补全 |
| 2026-12-22 | 1.0.5 | 项目成员 | 实现卖家注册（`SellerCmdFacadeImpl.register`、`SellerDomainFacadeImpl.create`、`SellerRepositoryImpl.save`）并补充单元/集成测试，更新卖家实现状态 |
| 2026-12-22 | 1.0.6 | 项目成员 | 实现卖家详情（`SellerQueryFacadeImpl.detail`、`SellerDomainFacadeImpl.getById/getByAccountId`、`SellerRepositoryImpl.findById/findByAccountId`）并补充单元/集成测试，更新卖家实现状态 |
| 2026-12-22 | 1.0.7 | 项目成员 | 实现卖家分页（`SellerQueryFacadeImpl.page`、`SellerDomainFacadeImpl.page`、`SellerRepositoryImpl.page`）并补充单元/集成测试，更新卖家实现状态 |
| 2026-12-22 | 1.0.8 | 项目成员 | 实现卖家资料修改（`SellerCmdFacadeImpl.update`、`SellerDomainFacadeImpl.update`、`SellerRepositoryImpl.update`）并补充单元/集成测试，更新卖家实现状态 |
| 2026-12-22 | 1.0.9 | 项目成员 | 实现卖家启停（`SellerCmdFacadeImpl.updateStatus`、`SellerDomainFacadeImpl.updateStatus`、`SellerRepositoryImpl.updateStatus`）并补充单元/集成测试，更新卖家实现状态 |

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
| Account | Password（VO） | 登录、角色、状态、改密 |
| Buyer | BuyerInfo（买家资料、合作状态）、AccountInfo（复用账号信息） | 买家资料、合作状态、关联账号 |
| Seller | SellerInfo（卖家资料、店铺名）、AccountInfo（复用账号信息） | 卖家资料、店铺名、关联账号 |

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

> 约定：`AccountFacade`、`BuyerFacade` 定义在 `user-service-client` 并标注 `@FeignClient`，是跨服务调用契约；在 user-service 进程内，Controller 注入的是 application 层的 `*FacadeImpl`（本服务未启用 Feign 代理）。成功响应统一由 `ResponseUtil.success` 包装，Controller 负责 `*VO ↔ *Request/*Response` 转换，`BizException` 由 `GlobalExceptionHandler` 转成 `ApiResponse`。
>
> 账号接口（`create`、`login`、`detail`、`page`、`updateStatus`、`changePassword`、`sendSmsCode`）均已按下列时序实现。除登录、短信验证码外，6.1 的接口都默认已通过 6.1.1 的 token 校验。

### 6.1 账号

#### 6.1.1 鉴权拦截（受保护接口通用）

`WebMvcConfig` 把 `TokenInterceptor` 注册到 `/api/**`，放行登录、短信验证码、买家注册、卖家注册。

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant TI as TokenInterceptor
    participant Tok as JwtTokenAbilityImpl
    participant TH as UserContextHolder
    participant Ctl as AccountController

    C->>TI: 受保护账号接口（Authorization: Bearer xxx）
    alt 有 Bearer token 且解析成功
        TI->>Tok: tokenAbilityProvider.getDefault().parse(token)
        Tok-->>TI: UserContext
        TI->>TH: set(userContext)
        TI->>Ctl: preHandle 返回 true，进入 Controller
        Ctl-->>C: ApiResponse
        TI->>TH: afterCompletion → clear()
    else 缺少 token 或解析失败
        TI-->>C: 401 ApiResponse(UNAUTHORIZED)
    end
```

#### 6.1.2 创建账号（已实现）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as AccountController
    participant F as AccountFacadeImpl
    participant Cmd as AccountCmdFacadeImpl
    participant DF as AccountDomainFacadeImpl
    participant Repo as AccountRepositoryImpl
    participant M as AccountMapper
    participant DB as 数据库
    participant Pwd as BCryptPasswordAbilityImpl

    C->>Ctl: POST /api/accounts/create（Bearer token）
    Ctl->>Ctl: AccountRequestConverter.toRequest(vo)
    Ctl->>F: create(CreateAccountRequest)
    F->>Cmd: create(request)
    Cmd->>DF: getByAccount(request.account)
    DF->>Repo: findByAccount(account)
    Repo->>M: selectOne(account = ?)
    M->>DB: SELECT * FROM account WHERE account = ?
    DB-->>M: AccountPO 或 null
    M-->>Repo: AccountPO 或 null
    Repo->>Repo: AccountPOConverter.toDomain(po)
    Repo-->>DF: Optional«Account»
    DF-->>Cmd: Account 或 null
    alt 账号已存在
        Cmd-->>F: 抛 BizException(ACCOUNT_EXISTS)
    else 账号不存在
        Cmd->>Cmd: new Account，填充 AccountInfo（account/name/phone/role）<br/>status=ENABLED
        Cmd->>Pwd: passwordAbilityProvider.getDefault().encode(rawPassword)
        Pwd-->>Cmd: BCrypt hash
        Cmd->>Cmd: Password.of(hash) 写入 AccountInfo
        Cmd->>DF: create(account)
        DF->>Repo: save(account)
        Repo->>Repo: AccountPOConverter.toPO(account)
        Repo->>M: insert(po)
        M->>DB: INSERT INTO account ...
        DB-->>M: 自增主键
        Repo->>Repo: 回填 id / accountId / 时间 / version
        Repo-->>DF: Account
        DF-->>Cmd: Account
        Cmd->>Cmd: AccountConverter.toResponse(account)
        Cmd-->>F: AccountResponse（手机号脱敏）
        F-->>Ctl: ApiResponse.success(AccountResponse)
        Ctl->>Ctl: AccountVOConverter.toVO(data)
        Ctl-->>C: ApiResponse«AccountResponseVO»
    end
```

#### 6.1.3 密码登录（已实现，免鉴权）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as AccountController
    participant F as AccountFacadeImpl
    participant Cmd as AccountCmdFacadeImpl
    participant DS as AccountDomainService
    participant DF as AccountDomainFacadeImpl
    participant Repo as AccountRepositoryImpl
    participant M as AccountMapper
    participant DB as 数据库
    participant Pwd as BCryptPasswordAbilityImpl
    participant Tok as JwtTokenAbilityImpl

    C->>Ctl: POST /api/accounts/login（免鉴权）
    Ctl->>Ctl: AccountRequestConverter.toRequest(vo)
    Ctl->>F: login(LoginRequest)
    F->>Cmd: login(request)
    Cmd->>DS: normalizeAccount(request.account)
    DS-->>Cmd: trim 后的账号（空则 ACCOUNT_EMPTY）
    Cmd->>DF: getByAccount(accountName)
    DF->>Repo: findByAccount(accountName)
    Repo->>M: selectOne(account = ?)
    M->>DB: SELECT * FROM account WHERE account = ?
    DB-->>M: AccountPO 或 null
    M-->>Repo: AccountPO 或 null
    Repo->>Repo: AccountPOConverter.toDomain(po)
    Repo-->>DF: Optional«Account»
    DF-->>Cmd: Account 或 null
    Cmd->>Cmd: passwordAbilityProvider.getDefault() 选中 BCrypt 实现
    Cmd->>DS: checkLogin(account, rawPassword, passwordAbility)
    DS->>DS: assertEnabled（禁用则 ACCOUNT_DISABLED）
    DS->>DS: verifyPassword → Password.matches → BCrypt.matches
    DS-->>Cmd: 校验通过（否则 LOGIN_FAILED）
    Cmd->>Cmd: new UserContext(accountId, userId, role, name)
    Cmd->>Cmd: tokenAbilityProvider.getDefault() 选中 JWT 实现
    Cmd->>Tok: issue(userContext)
    Tok-->>Cmd: JWT token
    Cmd-->>F: LoginResponse
    F-->>Ctl: ApiResponse.success(LoginResponse)
    Ctl->>Ctl: AccountVOConverter.toVO(data)
    Ctl-->>C: ApiResponse«LoginResponseVO»
```

#### 6.1.4 账号详情（已实现）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as AccountController
    participant F as AccountFacadeImpl
    participant Q as AccountQueryFacadeImpl
    participant DF as AccountDomainFacadeImpl
    participant Repo as AccountRepositoryImpl
    participant M as AccountMapper
    participant DB as 数据库

    C->>Ctl: GET /api/accounts/{accountId}（Bearer token）
    Ctl->>F: detail(accountId)
    F->>Q: detail(accountId)
    Q->>DF: getById(accountId)
    DF->>Repo: findById(accountId)
    Repo->>M: selectById(id)
    M->>DB: SELECT * FROM account WHERE id = ?
    DB-->>M: AccountPO 或 null
    M-->>Repo: AccountPO
    Repo->>Repo: AccountPOConverter.toDomain(po)
    Repo-->>DF: Optional«Account»
    alt 不存在
        DF-->>Q: 抛 BizException(ACCOUNT_NOT_FOUND)
    else 存在
        DF-->>Q: Account
        Q->>Q: AccountConverter.toResponse(account)<br/>手机号脱敏
        Q-->>F: AccountResponse
        F-->>Ctl: ApiResponse.success(AccountResponse)
        Ctl->>Ctl: AccountVOConverter.toVO(data)
        Ctl-->>C: ApiResponse«AccountResponseVO»
    end
```

#### 6.1.5 账号分页（已实现）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as AccountController
    participant F as AccountFacadeImpl
    participant Q as AccountQueryFacadeImpl
    participant DF as AccountDomainFacadeImpl
    participant Repo as AccountRepositoryImpl
    participant M as AccountMapper
    participant DB as 数据库

    C->>Ctl: GET /api/accounts/page?page=1&size=10&keyword=&status=
    Ctl->>F: page(page, size, keyword, status)
    F->>Q: page(page, size, keyword, status)
    Q->>DF: page(page, size, keyword, status)
    DF->>Repo: page(page, size, keyword, status)
    Repo->>Repo: LambdaQueryWrapper：keyword 模糊匹配 account/name<br/>status 精确匹配，id 倒序
    Repo->>M: selectPage(new Page(page, size), wrapper)
    M->>DB: SELECT ... FROM account WHERE ... LIMIT ...
    DB-->>M: Page«AccountPO»
    M-->>Repo: Page«AccountPO»
    Repo->>Repo: AccountPOConverter.toDomain 逐条转
    Repo-->>DF: PageResult«Account»
    DF-->>Q: PageResult«Account»
    Q->>Q: AccountConverter.toResponse 逐条转（手机号脱敏）
    Q-->>F: PageResult«AccountResponse»
    F-->>Ctl: ApiResponse.success(PageResult«AccountResponse»)
    Ctl->>Ctl: toVOPage → AccountVOConverter.toVO 逐条转
    Ctl-->>C: ApiResponse«PageResult«AccountResponseVO»»
```

#### 6.1.6 启停账号（已实现）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as AccountController
    participant F as AccountFacadeImpl
    participant TH as UserContextHolder
    participant Cmd as AccountCmdFacadeImpl
    participant DF as AccountDomainFacadeImpl
    participant Repo as AccountRepositoryImpl
    participant M as AccountMapper
    participant DB as 数据库

    C->>Ctl: PUT /api/accounts/{accountId}/status<br/>{status}
    Ctl->>Ctl: AccountRequestConverter.toRequest(vo)
    Ctl->>F: updateStatus(accountId, UpdateStatusRequest)
    F->>TH: get()
    alt current == null
        F-->>Ctl: 抛 BizException(UNAUTHORIZED)
    else accountId 与当前登录人不一致
        F-->>Ctl: 抛 BizException(ONLY_OPERATE_SELF_ACCOUNT)
    else 本人
        F->>Cmd: updateStatus(accountId, status)
        Cmd->>DF: updateStatus(accountId, userStatus)
        DF->>Repo: findById(accountId)
        Repo->>M: selectById(id)
        M->>DB: SELECT * FROM account WHERE id = ?
        DB-->>M: AccountPO 或 null
        M-->>Repo: AccountPO
        Repo-->>DF: Optional«Account»
        DF->>DF: 为空抛 ACCOUNT_NOT_FOUND
        DF->>Repo: updateStatus(id, userStatus)
        Repo->>Repo: AccountPO 只填 id / status / updatedAt
        Repo->>M: updateById(po)
        M->>DB: UPDATE account SET status=?, updated_at=? WHERE id=?
        DB-->>M: 影响行数
        Repo-->>DF: void
        DF-->>Cmd: void
        F-->>Ctl: ApiResponse.success()
        Ctl-->>C: ApiResponse«Void»
    end
```

#### 6.1.7 修改密码（已实现）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as AccountController
    participant F as AccountFacadeImpl
    participant TH as UserContextHolder
    participant Cmd as AccountCmdFacadeImpl
    participant Pwd as BCryptPasswordAbilityImpl
    participant DF as AccountDomainFacadeImpl
    participant DS as AccountDomainService
    participant Repo as AccountRepositoryImpl
    participant M as AccountMapper
    participant DB as 数据库

    C->>Ctl: PUT /api/accounts/{accountId}/password<br/>{oldPassword, newPassword}
    Ctl->>Ctl: AccountRequestConverter.toRequest(vo)
    Ctl->>F: changePassword(accountId, ChangePasswordRequest)
    F->>TH: get()
    alt current == null
        F-->>Ctl: 抛 BizException(UNAUTHORIZED)
    else accountId 与当前登录人不一致
        F-->>Ctl: 抛 BizException(ONLY_MODIFY_SELF_PASSWORD)
    else 本人
        F->>Cmd: changePassword(accountId, request)
        Cmd->>Cmd: passwordAbilityProvider.getDefault()
        Cmd->>DF: changePassword(id, oldPassword, newPassword, passwordAbility)
        DF->>Repo: findById(id)
        Repo->>M: selectById(id)
        M->>DB: SELECT * FROM account WHERE id = ?
        DB-->>M: AccountPO 或 null
        M-->>Repo: AccountPO
        Repo-->>DF: Optional«Account»
        DF->>DF: 为空抛 ACCOUNT_NOT_FOUND
        DF->>DS: verifyPassword(account, oldPassword, passwordAbility)
        DS->>Pwd: matches(oldPassword, hash)
        Pwd-->>DS: true / false
        alt 原密码不匹配
            DS-->>DF: 抛 BizException(LOGIN_FAILED)
            Note over DF: 统一转为 PASSWORD_ERROR
        else 原密码匹配
            DF->>DS: changePassword(account, newPassword, passwordAbility)
            DS->>Pwd: encode(newPassword)
            Pwd-->>DS: BCrypt hash
            DS-->>DF: 写入 AccountInfo.password
            DF->>Repo: updatePassword(id, hash)
            Repo->>M: updateById(PO 仅 id / passwordHash / updatedAt)
            M->>DB: UPDATE account SET password_hash=?, updated_at=? WHERE id=?
            DB-->>M: 影响行数
            Repo-->>DF: void
            DF-->>Cmd: void
            F-->>Ctl: ApiResponse.success()
            Ctl-->>C: ApiResponse«Void»
        end
    end
```

#### 6.1.8 短信验证码（已实现，免鉴权）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as AccountController
    participant F as AccountFacadeImpl
    participant Cmd as AccountCmdFacadeImpl
    participant Sms as SmsAbilityImpl
    participant Proxy as SmsProxy
    participant Ext as 外部短信服务

    C->>Ctl: POST /api/accounts/sms-code（免鉴权）
    Ctl->>Ctl: AccountRequestConverter.toRequest(vo)
    Ctl->>F: sendSmsCode(SmsCodeRequest)
    F->>Cmd: sendSmsCode(request)
    Cmd->>Sms: sendCode(phone)
    Sms->>Proxy: send(SmsSendRequest)
    Proxy->>Ext: RestClient POST 配置的短信服务地址
    alt 外部服务正常
        Ext-->>Proxy: SmsSendResponse(code)
        Proxy-->>Sms: SmsSendResponse
    else 调用异常
        Proxy->>Proxy: 捕获异常，降级为 mock 验证码
        Proxy-->>Sms: SmsSendResponse(code=123456)
    end
    Sms-->>Cmd: code
    Cmd-->>F: SmsCodeResponse
    F-->>Ctl: ApiResponse.success(SmsCodeResponse)
    Ctl->>Ctl: AccountVOConverter.toVO(data)
    Ctl-->>C: ApiResponse«SmsCodeResponseVO»
```

#### 6.1.9 账号返回与异常

- 返回转换：`Account` → `AccountConverter.toResponse`（`phone` 脱敏、`status` 转 code、`role` 转名称）→ `*FacadeImpl` 用 `ResponseUtil.success` 包装 → Controller 用 `AccountVOConverter` 转成 `*VO`；分页由 Controller 的 `toVOPage` 逐条转换。
- 异常：`AccountDomainService`、各门面、仓储抛出的 `BizException` 由 `GlobalExceptionHandler` 统一处理：`LOGIN_FAILED` / `UNAUTHORIZED` → 401，`ACCOUNT_DISABLED` → 403，`ACCOUNT_EXISTS` / `DUPLICATE_ACCOUNT_OR_PHONE` → 409，其余业务错误 → 400；其中 `ACCOUNT_NOT_FOUND`（1013）当前未在 `GlobalExceptionHandler.toStatus` 中单独映射到 404，实际返回 400。

### 6.2 买家

> `BuyerFacade` 同样定义在 `user-service-client`，本服务内注入 `BuyerFacadeImpl`。买家注册免鉴权；详情、分页、修改资料、启停都受 6.1.1 的 token 校验保护。买家聚合 `Buyer` 由 `BuyerInfo`（买家自己的字段）和复用的 `AccountInfo`（账号信息）组成，注册时在同一事务内写入 `account` 与 `buyer` 两张表，查询时从 `account` 表回填完整 `AccountInfo`。
>
> 实现状态：注册、详情、分页、修改资料、启停均已实现。

#### 6.2.1 注册买家（已实现，免鉴权）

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

    C->>Ctl: POST /api/buyers/register（免鉴权）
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
        Cmd->>Cmd: new Account，填充 AccountInfo（account/name/phone）<br/>status=ENABLED、role=BUYER
        Cmd->>Pwd: passwordAbilityProvider.getDefault().encode(rawPassword)
        Pwd-->>Cmd: BCrypt hash
        Cmd->>Cmd: Password.of(hash) 写入 AccountInfo
        Cmd->>ADF: create(account)
        ADF->>AR: save(account)
        AR->>AR: AccountPOConverter.toPO(account)
        AR->>AM: insert(AccountPO)
        AM->>DB: INSERT INTO account ...
        DB-->>AM: 自增主键
        AM-->>AR: 影响行数（po.id 已回填）
        AR->>AR: 回填 account.id / accountInfo.accountId / 时间 / version
        AR-->>ADF: Account
        ADF-->>Cmd: savedAccount
        Cmd->>BDS: create(savedAccount, name, phone)
        BDS-->>Cmd: Buyer（复用 savedAccount.accountInfo<br/>buyerInfo 填 name/phone/status=ENABLED/cooperationStatus=1）
        Cmd->>BDF: create(buyer)
        BDF->>BR: save(buyer)
        BR->>BR: BuyerPOConverter.toPO(buyer)
        BR->>BM: insert(BuyerPO)
        BM->>DB: INSERT INTO buyer ...
        DB-->>BM: 自增主键
        BM-->>BR: 影响行数（po.id 已回填）
        BR->>BR: 回填 buyer.id / buyerInfo.buyerId / 时间 / version
        BR-->>BDF: Buyer
        BDF-->>Cmd: savedBuyer
        Cmd->>Cmd: BuyerConverter.toResponse(savedBuyer)<br/>手机号脱敏
        Cmd-->>F: BuyerResponse
        F-->>Ctl: ApiResponse.success(BuyerResponse)
        Ctl->>Ctl: BuyerVOConverter.toVO(data)
        Ctl-->>C: ApiResponse«BuyerResponseVO»
        Note over Cmd: 方法返回后事务提交
    end
    Note over Cmd,DB: 任一步抛异常则 account 与 buyer 一起回滚
```

#### 6.2.2 买家详情（已实现）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as BuyerController
    participant F as BuyerFacadeImpl
    participant Q as BuyerQueryFacadeImpl
    participant BDF as BuyerDomainFacadeImpl
    participant BR as BuyerRepositoryImpl
    participant BM as BuyerMapper
    participant AR as AccountRepositoryImpl
    participant AM as AccountMapper
    participant DB as 数据库

    C->>Ctl: GET /api/buyers/{buyerId}（Bearer token，先过 6.1.1）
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
        BDF->>BDF: Account.accountInfo 挂回 buyer.accountInfo
        BDF-->>Q: Buyer（完整 AccountInfo）
        Q->>Q: BuyerConverter.toResponse(buyer)<br/>手机号脱敏
        Q-->>F: BuyerResponse
        F-->>Ctl: ApiResponse.success(BuyerResponse)
        Ctl->>Ctl: BuyerVOConverter.toVO(data)
        Ctl-->>C: ApiResponse«BuyerResponseVO»
    end
```

#### 6.2.3 买家分页（已实现）

`BuyerQueryFacadeImpl.page` 调用领域门面分页，用 `BuyerConverter` 把 `Buyer` 转成 `BuyerResponse`（手机号脱敏）并保留分页元数据；领域门面通过 `findByIds` 批量回填 `AccountInfo`，完整时序如下：

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as BuyerController
    participant F as BuyerFacadeImpl
    participant Q as BuyerQueryFacadeImpl
    participant BDF as BuyerDomainFacadeImpl
    participant BR as BuyerRepositoryImpl
    participant BM as BuyerMapper
    participant AR as AccountRepositoryImpl
    participant AM as AccountMapper
    participant DB as 数据库

    C->>Ctl: GET /api/buyers/page?page=1&size=10&keyword=&status=（Bearer token）
    Ctl->>F: page(page, size, keyword, status)
    F->>Q: page(page, size, keyword, status)
    Q->>BDF: page(page, size, keyword, status)
    BDF->>BR: page(page, size, keyword, status)
    BR->>BR: LambdaQueryWrapper：keyword 模糊匹配 name/phone<br/>status 精确匹配，id 倒序
    BR->>BM: selectPage(new Page(page, size), wrapper)
    BM->>DB: SELECT ... FROM buyer WHERE ... LIMIT ...
    DB-->>BM: Page«BuyerPO»
    BM-->>BR: Page«BuyerPO»
    BR->>BR: BuyerPOConverter.toDomain 逐条转
    BR-->>BDF: PageResult«Buyer»
    BDF->>BDF: enrichList(list)，收集不重复 accountId
    BDF->>AR: findByIds(accountIds)
    AR->>AM: selectBatchIds(ids)
    AM->>DB: SELECT * FROM account WHERE id IN (...)
    DB-->>AM: List«AccountPO»
    AM-->>AR: List«AccountPO»
    AR->>AR: AccountPOConverter.toDomain 逐条转
    AR-->>BDF: List«Account»
    BDF->>BDF: 构建 Map«accountId, AccountInfo» 并回填每个 Buyer
    BDF-->>Q: PageResult«Buyer»
    Q->>Q: BuyerConverter.toResponse 逐条转（手机号脱敏）
    Q-->>F: PageResult«BuyerResponse»
    F-->>Ctl: ApiResponse.success(PageResult«BuyerResponse»)
    Ctl->>Ctl: toVOPage → BuyerVOConverter.toVO 逐条转
    Ctl-->>C: ApiResponse«PageResult«BuyerResponseVO»»
```

#### 6.2.4 修改买家资料（已实现）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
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

    C->>Ctl: PUT /api/buyers/{buyerId}（Bearer token，先过 6.1.1）
    Ctl->>Ctl: BuyerRequestConverter.toRequest(vo)
    Ctl->>F: update(buyerId, UpdateBuyerRequest)
    F->>Cmd: update(buyerId, request)
    Cmd->>BDF: update(buyerId, consumer)<br/>consumer 内调用 BuyerDomainService.updateProfile
    BDF->>BR: update(buyerId, consumer)
    BR->>BR: findById(buyerId)
    BR->>BM: selectById(id)
    BM->>DB: SELECT * FROM buyer WHERE id = ?
    DB-->>BM: BuyerPO 或 null
    BM-->>BR: BuyerPO
    BR->>BR: BuyerPOConverter.toDomain(po)，为空抛 BUYER_NOT_FOUND
    BR->>BR: 深拷贝 after = toDomain(toPO(before))
    BR->>BDS: consumer.accept(after) → updateProfile
    BDS-->>BR: 仅非空字段生效（非法合作状态抛 COOPERATION_STATUS_INVALID）
    BR->>BR: 对比 before/after 的 name、phone、cooperationStatus、status<br/>只填变化字段，无变化直接返回
    BR->>BM: updateById(变化字段 + id + updatedAt)
    BM->>DB: UPDATE buyer SET ... WHERE id = ?
    DB-->>BM: 影响行数
    BM-->>BR: 影响行数
    BR-->>BDF: void
    BDF-->>Cmd: void
    Cmd->>BDF: getById(buyerId)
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
    BDF->>BDF: 回填 AccountInfo
    BDF-->>Cmd: Buyer（更新后）
    Cmd->>Cmd: BuyerConverter.toResponse(buyer)
    Cmd-->>F: BuyerResponse
    F-->>Ctl: ApiResponse.success(BuyerResponse)
    Ctl->>Ctl: BuyerVOConverter.toVO(data)
    Ctl-->>C: ApiResponse«BuyerResponseVO»
```

#### 6.2.5 启停买家（已实现）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as BuyerController
    participant F as BuyerFacadeImpl
    participant Cmd as BuyerCmdFacadeImpl
    participant BDF as BuyerDomainFacadeImpl
    participant BR as BuyerRepositoryImpl
    participant BM as BuyerMapper
    participant AR as AccountRepositoryImpl
    participant AM as AccountMapper
    participant DB as 数据库

    C->>Ctl: PUT /api/buyers/{buyerId}/status<br/>{status}（Bearer token，先过 6.1.1）
    Ctl->>Ctl: BuyerRequestConverter.toRequest(vo) → UpdateStatusRequest
    Ctl->>F: updateStatus(buyerId, request)
    F->>Cmd: updateStatus(buyerId, request.getStatus())
    Cmd->>Cmd: UserStatusEnum.from(status)<br/>null 或未知值抛 STATUS_INVALID
    Cmd->>BDF: updateStatus(buyerId, userStatus)
    BDF->>BR: findById(buyerId)
    BR->>BM: selectById(id)
    BM->>DB: SELECT * FROM buyer WHERE id = ?
    DB-->>BM: BuyerPO 或 null
    BM-->>BR: BuyerPO
    BR->>BR: BuyerPOConverter.toDomain(po)
    BR-->>BDF: Optional«Buyer»
    BDF->>BDF: 为空抛 BUYER_NOT_FOUND
    BDF->>AR: findById(accountId)
    AR->>AM: selectById(accountId)
    AM->>DB: SELECT * FROM account WHERE id = ?
    DB-->>AM: AccountPO
    AM-->>AR: AccountPO
    AR-->>BDF: Account
    BDF->>BDF: AccountInfo 回填 buyer
    BDF->>BR: updateStatus(buyerId, userStatus)
    BR->>BR: BuyerPO 只填 id / status / updatedAt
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

#### 6.2.6 买家返回与异常

- 返回转换：`Buyer` → `BuyerConverter.toResponse`（`phone` 脱敏、`status` 转 code、`name` 取 `buyerInfo.name`、`accountId` 取 `accountInfo.accountId`、`cooperationStatus` 取 `buyerInfo.cooperationStatus`）→ `*FacadeImpl` 用 `ResponseUtil.success` 包装 → Controller 用 `BuyerVOConverter` 转成 `*VO`；分页由 Controller 的 `toVOPage` 逐条转换。
- 注册事务：`BuyerCmdFacadeImpl.register` 标注 `@Transactional`，先保存 `account`、再用其 `id` 保存 `buyer`；账号已存在时在应用服务中先查一次，数据库唯一索引兜底，`DuplicateKeyException` 转为 409。
- 聚合回填：`Buyer` 只持久化 `account_id` 和 `BuyerInfo` 字段，详情和分页通过 `AccountRepository` 查询 `account` 表回填完整 `AccountInfo`，分页使用 `findByIds` 批量回填避免 N+1。
- 异常：`BizException` 由 `GlobalExceptionHandler` 转换：`BUYER_NOT_FOUND`（2001）→ 404，`ACCOUNT_EXISTS` / `DUPLICATE_ACCOUNT_OR_PHONE` → 409，`STATUS_INVALID` / `COOPERATION_STATUS_INVALID` / 参数校验失败 → 400，`UNAUTHORIZED` → 401。
- 权限：`BuyerFacadeImpl` 当前未做“仅本人”或角色校验，任何有效 token 均可按 `buyerId` 查询、修改或启停买家；修改资料只写 `buyer` 表，不同步 `account` 表。

### 6.3 卖家

> `SellerFacade` 与 `BuyerFacade` 一样定义在 `user-service-client` 并标注 `@FeignClient`；本服务内 Controller 注入的是 application 层的 `SellerFacadeImpl`。卖家注册免鉴权；详情、分页、修改资料、启停都受 6.1.1 的 token 校验保护。卖家聚合 `Seller` 由 `SellerInfo`（`name`、`phone`、`shopName`、`status`）和复用的 `AccountInfo`（账号信息）组成，注册时在同一事务内写入 `account` 与 `seller` 两张表，查询时从 `account` 表回填完整 `AccountInfo`。
>
> 实现状态：卖家**注册、详情、分页、修改、启停链路均已实现**（注册：`SellerCmdFacadeImpl.register`、`SellerDomainFacadeImpl.create`、`SellerRepositoryImpl.save`；详情：`SellerQueryFacadeImpl.detail`、`SellerDomainFacadeImpl.getById/getByAccountId`、`SellerRepositoryImpl.findById/findByAccountId`；分页：`SellerQueryFacadeImpl.page`、`SellerDomainFacadeImpl.page`、`SellerRepositoryImpl.page`；修改：`SellerCmdFacadeImpl.update`、`SellerDomainFacadeImpl.update`、`SellerRepositoryImpl.update`；启停：`SellerCmdFacadeImpl.updateStatus`、`SellerDomainFacadeImpl.updateStatus`、`SellerRepositoryImpl.updateStatus`，并补充单元/集成测试）。下面 6.3.1 的卖家业务流程与 6.3.2–6.3.6 的注册、详情、分页、修改、启停时序均与当前实现一致。

#### 6.3.1 卖家业务流程（目标）

```mermaid
flowchart TD
    A["卖家/客户端"] --> B{"是否已有账号"}
    B -- "否" --> C["POST /api/sellers/register<br/>免鉴权"]
    B -- "是" --> D["POST /api/accounts/login<br/>账号密码登录，获取 Bearer token"]
    C --> C1{"account 是否已存在"}
    C1 -- "是" --> C2["409 ACCOUNT_EXISTS"]
    C1 -- "否" --> C3["BCrypt 加密密码<br/>创建 account（role=SELLER）<br/>创建 seller 档案<br/>同一事务提交"]
    C3 --> D
    D --> E{"TokenInterceptor<br/>校验 Bearer token"}
    E -- "失败" --> E1["401 UNAUTHORIZED"]
    E -- "通过" --> F["卖家已登录"]
    F --> G["GET /api/sellers/{sellerId}<br/>查看卖家详情"]
    F --> H["PUT /api/sellers/{sellerId}<br/>修改 name / phone / shopName"]
    F --> I["GET /api/sellers/page<br/>按关键字与状态分页"]
    F --> J["PUT /api/sellers/{sellerId}/status<br/>启用或禁用"]
    G --> K["SellerResponseVO（手机号脱敏）"]
    H --> K
    I --> K
    J --> J1{"status 是否合法"}
    J1 -- "否" --> J2["400 STATUS_INVALID"]
    J1 -- "是" --> J3["更新 seller.status"]
    J3 --> K
```

> 说明：`/api/accounts/login` 属于账号接口（见 6.1.3）；卖家注册后的登录复用账号登录，签发 `role=SELLER` 的 JWT。当前示例未实现 RBAC，也未在 `SellerFacadeImpl` 中做“仅本人”校验，任何有效 token 均可按 `sellerId` 访问卖家接口（与买家一致，属于示例简化）。

#### 6.3.2 注册卖家（已实现，免鉴权）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as SellerController
    participant F as SellerFacadeImpl
    participant Cmd as SellerCmdFacadeImpl
    participant ADF as AccountDomainFacadeImpl
    participant AR as AccountRepositoryImpl
    participant AM as AccountMapper
    participant Pwd as BCryptPasswordAbilityImpl
    participant SDS as SellerDomainService
    participant SDF as SellerDomainFacadeImpl
    participant SR as SellerRepositoryImpl
    participant SM as SellerMapper
    participant DB as 数据库

    C->>Ctl: POST /api/sellers/register（免鉴权）<br/>{account, password, name, phone, shopName}
    Ctl->>Ctl: SellerRequestConverter.toRequest(vo)
    Ctl->>F: register(RegisterSellerRequest)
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
        Cmd->>Cmd: new Account，填充 AccountInfo（account/name/phone）<br/>status=ENABLED、role=SELLER
        Cmd->>Pwd: passwordAbilityProvider.getDefault().encode(rawPassword)
        Pwd-->>Cmd: BCrypt hash
        Cmd->>Cmd: Password.of(hash) 写入 AccountInfo
        Cmd->>ADF: create(account)
        ADF->>AR: save(account)
        AR->>AR: AccountPOConverter.toPO(account)
        AR->>AM: insert(AccountPO)
        AM->>DB: INSERT INTO account ...
        DB-->>AM: 自增主键
        AM-->>AR: 影响行数（po.id 已回填）
        AR->>AR: 回填 account.id / accountInfo.accountId / 时间 / version
        AR-->>ADF: Account
        ADF-->>Cmd: savedAccount
        Cmd->>SDS: create(savedAccount, name, phone, shopName)
        SDS-->>Cmd: Seller（复用 savedAccount.accountInfo<br/>sellerInfo 填 name/phone/shopName/status=ENABLED）
        Cmd->>SDF: create(seller)
        SDF->>SR: save(seller)
        SR->>SR: SellerPOConverter.toPO(seller)
        SR->>SM: insert(SellerPO)
        SM->>DB: INSERT INTO seller ...
        DB-->>SM: 自增主键
        SM-->>SR: 影响行数（po.id 已回填）
        SR->>SR: 回填 seller.id / sellerInfo.sellerId / 时间 / version
        SR-->>SDF: Seller
        SDF-->>Cmd: savedSeller
        Cmd->>Cmd: SellerConverter.toResponse(savedSeller)<br/>手机号脱敏
        Cmd-->>F: SellerResponse
        F-->>Ctl: ApiResponse.success(SellerResponse)
        Ctl->>Ctl: SellerVOConverter.toVO(data)
        Ctl-->>C: ApiResponse«SellerResponseVO»
        Note over Cmd: 方法返回后事务提交
    end
    Note over Cmd,DB: 任一步抛异常则 account 与 seller 一起回滚
```

#### 6.3.3 卖家详情（已实现）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as SellerController
    participant F as SellerFacadeImpl
    participant Q as SellerQueryFacadeImpl
    participant SDF as SellerDomainFacadeImpl
    participant SR as SellerRepositoryImpl
    participant SM as SellerMapper
    participant AR as AccountRepositoryImpl
    participant AM as AccountMapper
    participant DB as 数据库

    C->>Ctl: GET /api/sellers/{sellerId}（Bearer token，先过 6.1.1）
    Ctl->>F: detail(sellerId)
    F->>Q: detail(sellerId)
    Q->>SDF: getById(sellerId)
    SDF->>SR: findById(sellerId)
    SR->>SM: selectById(id)
    SM->>DB: SELECT * FROM seller WHERE id = ?
    DB-->>SM: SellerPO 或 null
    SM-->>SR: SellerPO
    SR->>SR: SellerPOConverter.toDomain(po)
    SR-->>SDF: Optional«Seller»
    alt 卖家不存在
        SDF-->>Q: 抛 BizException(SELLER_NOT_FOUND)
    else 卖家存在
        SDF->>SDF: enrich(seller)，取 seller.accountInfo.accountId
        SDF->>AR: findById(accountId)
        AR->>AM: selectById(accountId)
        AM->>DB: SELECT * FROM account WHERE id = ?
        DB-->>AM: AccountPO
        AM-->>AR: AccountPO
        AR->>AR: AccountPOConverter.toDomain(po)
        AR-->>SDF: Optional«Account»
        SDF->>SDF: Account.accountInfo 挂回 seller.accountInfo
        SDF-->>Q: Seller（完整 AccountInfo）
        Q->>Q: SellerConverter.toResponse(seller)<br/>手机号脱敏
        Q-->>F: SellerResponse
        F-->>Ctl: ApiResponse.success(SellerResponse)
        Ctl->>Ctl: SellerVOConverter.toVO(data)
        Ctl-->>C: ApiResponse«SellerResponseVO»
    end
```

#### 6.3.4 卖家分页（已实现）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as SellerController
    participant F as SellerFacadeImpl
    participant Q as SellerQueryFacadeImpl
    participant SDF as SellerDomainFacadeImpl
    participant SR as SellerRepositoryImpl
    participant SM as SellerMapper
    participant AR as AccountRepositoryImpl
    participant AM as AccountMapper
    participant DB as 数据库

    C->>Ctl: GET /api/sellers/page?page=1&size=10&keyword=&status=（Bearer token，先过 6.1.1）
    Ctl->>F: page(page, size, keyword, status)
    F->>Q: page(page, size, keyword, status)
    Q->>SDF: page(page, size, keyword, status)
    SDF->>SR: page(page, size, keyword, status)
    SR->>SR: LambdaQueryWrapper：keyword 模糊匹配 name / phone / shopName<br/>status 精确匹配，id 倒序
    SR->>SM: selectPage(new Page(page, size), wrapper)
    SM->>DB: SELECT ... FROM seller WHERE ... LIMIT ...
    DB-->>SM: Page«SellerPO»
    SM-->>SR: Page«SellerPO»
    SR->>SR: SellerPOConverter.toDomain 逐条转
    SR-->>SDF: PageResult«Seller»
    SDF->>SDF: enrichList(list)，收集不重复 accountId
    SDF->>AR: findByIds(accountIds)
    AR->>AM: selectBatchIds(ids)
    AM->>DB: SELECT * FROM account WHERE id IN (...)
    DB-->>AM: List«AccountPO»
    AM-->>AR: List«AccountPO»
    AR->>AR: AccountPOConverter.toDomain 逐条转
    AR-->>SDF: List«Account»
    SDF->>SDF: 构建 Map«accountId, AccountInfo» 并回填每个 Seller
    SDF-->>Q: PageResult«Seller»
    Q->>Q: SellerConverter.toResponse 逐条转（手机号脱敏）
    Q-->>F: PageResult«SellerResponse»
    F-->>Ctl: ApiResponse.success(PageResult«SellerResponse»)
    Ctl->>Ctl: toVOPage → SellerVOConverter.toVO 逐条转
    Ctl-->>C: ApiResponse«PageResult«SellerResponseVO»»
```

#### 6.3.5 修改卖家资料（已实现）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as SellerController
    participant F as SellerFacadeImpl
    participant Cmd as SellerCmdFacadeImpl
    participant SDF as SellerDomainFacadeImpl
    participant SR as SellerRepositoryImpl
    participant SM as SellerMapper
    participant SDS as SellerDomainService
    participant AR as AccountRepositoryImpl
    participant AM as AccountMapper
    participant DB as 数据库

    C->>Ctl: PUT /api/sellers/{sellerId}（Bearer token，先过 6.1.1）<br/>{name, phone, shopName}
    Ctl->>Ctl: SellerRequestConverter.toRequest(vo)
    Ctl->>F: update(sellerId, UpdateSellerRequest)
    F->>Cmd: update(sellerId, request)
    Cmd->>SDF: update(sellerId, consumer)<br/>consumer 内调用 SellerDomainService.updateProfile
    SDF->>SR: update(sellerId, consumer)
    SR->>SR: findById(sellerId)
    SR->>SM: selectById(id)
    SM->>DB: SELECT * FROM seller WHERE id = ?
    DB-->>SM: SellerPO 或 null
    SM-->>SR: SellerPO
    SR->>SR: SellerPOConverter.toDomain(po)，为空抛 SELLER_NOT_FOUND
    SR->>SR: 深拷贝 after = toDomain(toPO(before))
    SR->>SDS: consumer.accept(after) → updateProfile
    SDS-->>SR: name/phone/shopName 仅非空字段生效
    SR->>SR: 对比 before/after 的 name、phone、shopName、status<br/>只填变化字段，无变化直接返回
    SR->>SM: updateById(变化字段 + id + updatedAt)
    SM->>DB: UPDATE seller SET ... WHERE id = ?
    DB-->>SM: 影响行数
    SM-->>SR: 影响行数
    SR-->>SDF: void
    SDF-->>Cmd: void
    Cmd->>SDF: getById(sellerId)
    SDF->>SR: findById(sellerId)
    SR->>SM: selectById(id)
    SM->>DB: SELECT * FROM seller WHERE id = ?
    DB-->>SM: SellerPO
    SM-->>SR: SellerPO
    SR-->>SDF: Seller
    SDF->>AR: findById(accountId)
    AR->>AM: selectById(accountId)
    AM->>DB: SELECT * FROM account WHERE id = ?
    DB-->>AM: AccountPO
    AM-->>AR: AccountPO
    AR-->>SDF: Account
    SDF->>SDF: 回填 AccountInfo
    SDF-->>Cmd: Seller（更新后）
    Cmd->>Cmd: SellerConverter.toResponse(seller)
    Cmd-->>F: SellerResponse
    F-->>Ctl: ApiResponse.success(SellerResponse)
    Ctl->>Ctl: SellerVOConverter.toVO(data)
    Ctl-->>C: ApiResponse«SellerResponseVO»
```

#### 6.3.6 启停卖家（已实现）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant Ctl as SellerController
    participant F as SellerFacadeImpl
    participant Cmd as SellerCmdFacadeImpl
    participant SDF as SellerDomainFacadeImpl
    participant SR as SellerRepositoryImpl
    participant SM as SellerMapper
    participant AR as AccountRepositoryImpl
    participant AM as AccountMapper
    participant DB as 数据库

    C->>Ctl: PUT /api/sellers/{sellerId}/status<br/>{status}（Bearer token，先过 6.1.1）
    Ctl->>Ctl: SellerRequestConverter.toRequest(vo) → UpdateStatusRequest
    Ctl->>F: updateStatus(sellerId, request)
    F->>Cmd: updateStatus(sellerId, request.getStatus())
    Cmd->>Cmd: UserStatusEnum.from(status)<br/>null 或未知值抛 STATUS_INVALID
    Cmd->>SDF: updateStatus(sellerId, userStatus)
    SDF->>SR: findById(sellerId)
    SR->>SM: selectById(id)
    SM->>DB: SELECT * FROM seller WHERE id = ?
    DB-->>SM: SellerPO 或 null
    SM-->>SR: SellerPO
    SR->>SR: SellerPOConverter.toDomain(po)
    SR-->>SDF: Optional«Seller»
    SDF->>SDF: 为空抛 SELLER_NOT_FOUND
    SDF->>AR: findById(accountId)
    AR->>AM: selectById(accountId)
    AM->>DB: SELECT * FROM account WHERE id = ?
    DB-->>AM: AccountPO
    AM-->>AR: AccountPO
    AR-->>SDF: Account
    SDF->>SDF: AccountInfo 回填 seller
    SDF->>SR: updateStatus(sellerId, userStatus)
    SR->>SR: SellerPO 只填 id / status / updatedAt
    SR->>SM: updateById(po)
    SM->>DB: UPDATE seller SET status=?, updated_at=? WHERE id=?
    DB-->>SM: 影响行数
    SM-->>SR: 影响行数
    SR-->>SDF: void
    SDF-->>Cmd: void
    Cmd-->>F: void
    F-->>Ctl: ApiResponse.success()
    Ctl-->>C: ApiResponse«Void»
```

#### 6.3.7 卖家返回与异常（已实现）

- 返回转换：`Seller` → `SellerConverter.toResponse`（`sellerId` 取 `id`、`accountId` 取 `accountInfo.accountId`、`name` / `phone` / `shopName` / `status` 取 `sellerInfo`，`phone` 脱敏）→ `*FacadeImpl` 用 `ResponseUtil.success` 包装 → Controller 用 `SellerVOConverter` 转成 `*VO`；分页由 Controller 的 `toVOPage` 逐条转换。
- 注册事务：`SellerCmdFacadeImpl.register` 标注 `@Transactional`，先保存 `account`（role=SELLER）、再用其 `id` 保存 `seller`；账号已存在时在应用服务中先查一次（`ACCOUNT_EXISTS`），数据库唯一索引兜底，`DuplicateKeyException` 转为 409。
- 聚合回填：`Seller` 只持久化 `account_id` 和 `SellerInfo` 字段，详情和分页通过 `AccountRepository` 查询 `account` 表回填完整 `AccountInfo`，分页使用 `findByIds` 批量回填避免 N+1。
- 异常：`BizException` 由 `GlobalExceptionHandler` 转换：`SELLER_NOT_FOUND`（3001）→ 404，`SELLER_DISABLED`（3002）→ 403，`ACCOUNT_EXISTS` / `DUPLICATE_ACCOUNT_OR_PHONE` → 409，`STATUS_INVALID` / 参数校验失败 → 400，`UNAUTHORIZED` → 401。
- 权限：`SellerFacadeImpl` 当前未做“仅本人”或角色校验，任何有效 token 均可按 `sellerId` 查询、修改或启停卖家；修改资料只写 `seller` 表，不同步 `account` 表（与买家一致，属于示例简化）。
- 实现状态：卖家注册、详情、分页、修改、启停均已实现。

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

### 8.6 账号分页、启停与改密

- 分页：`AccountQueryFacadeImpl.page` → `AccountDomainFacadeImpl.page` → `AccountRepositoryImpl.page`；`keyword` 对 `account` / `name` 模糊匹配，`status` 精确匹配，按 `id` 倒序；结果经 `AccountConverter` 脱敏转成 `AccountResponse`，再由 Controller 转 VO。
- 启停：`AccountFacadeImpl` 先用 `UserContextHolder` 校验“仅本人”，再调用 `AccountCmdFacadeImpl.updateStatus`；后者用 `UserStatusEnum.from` 校验状态码，经领域门面 `getById` 校验存在后，`AccountRepository.updateStatus` 只更新 `status` 和 `updated_at`。
- 改密：`AccountFacadeImpl` 同样校验“仅本人”；`AccountCmdFacadeImpl.changePassword` 取得 `PasswordAbility` 后调用领域门面；领域门面先 `getById`，由 `AccountDomainService.verifyPassword` 校验原密码（不匹配统一转 `PASSWORD_ERROR`），再由 `AccountDomainService.changePassword` 生成新的 BCrypt hash，最后 `AccountRepository.updatePassword` 只更新 `password_hash` 和 `updated_at`。
- 本人校验失败：无登录上下文 → `UNAUTHORIZED`；`accountId` 不是当前登录人 → 启停 `ONLY_OPERATE_SELF_ACCOUNT`、改密 `ONLY_MODIFY_SELF_PASSWORD`。
- 实现状态：分页、启停、改密均已实现。

### 8.7 买家分页、修改与启停

- 详情回填：`BuyerDomainFacadeImpl.getById` 先调用 `BuyerRepository.findById`（不存在抛 `BUYER_NOT_FOUND`），再通过 `AccountRepository.findById` 查询关联账号并把完整 `AccountInfo` 挂回 `Buyer`；`getByAccountId` 同理。分页使用 `AccountRepository.findByIds` 一次批量查询、按 `accountId` 回填，避免 N+1。
- 分页：`BuyerQueryFacadeImpl.page` → `BuyerDomainFacadeImpl.page` → `BuyerRepositoryImpl.page`；`keyword` 对 `name` / `phone` 模糊匹配，`status` 精确匹配，按 `id` 倒序；领域门面用 `AccountRepository.findByIds` 批量回填 `AccountInfo`，结果经 `BuyerConverter` 转 `BuyerResponse` 后由 Controller 转 VO，分页元数据 `total` / `page` / `size` 保持不变。
- 修改资料：`BuyerCmdFacadeImpl.update` 把 `Consumer<Buyer>` 交给 `BuyerDomainFacade.update` 再进入 `BuyerRepositoryImpl.update`；仓储先查 before、深拷贝 after，由 `BuyerDomainService.updateProfile` 只修改非空字段，再对 `name` / `phone` / `cooperationStatus` / `status` 做字段 diff，只回写变化字段（无变化直接返回），最后 `getById` 重新查询并回填 `AccountInfo` 后返回。
- 启停：`BuyerCmdFacadeImpl.updateStatus` 用 `UserStatusEnum.from` 校验状态（`null` 或未知值抛 `STATUS_INVALID`），经领域门面 `getById` 校验存在（同时回填账号信息）后，由 `BuyerRepository.updateStatus` 只更新 `status` 和 `updated_at`。
- 注册：`BuyerCmdFacadeImpl.register` 标注 `@Transactional`；先按账号判断重复（`ACCOUNT_EXISTS`），BCrypt 加密后创建 `account`（role=BUYER），再用 `BuyerDomainService.create` 组装 `BuyerInfo` 并保存 `buyer`，两次插入同事务提交或回滚；手机号唯一性由 `account.phone` 唯一索引兜底。
- 权限：`BuyerFacadeImpl` 当前未做“仅本人”或角色校验，任何有效 token 均可按 `buyerId` 操作；修改资料只更新 `buyer` 表，不同步 `account` 表。这是示例简化。
- 实现状态：注册、详情、分页、修改、启停均已实现。

### 8.8 卖家业务、分页、修改与启停（已实现）

- 注册：`SellerCmdFacadeImpl.register` 标注 `@Transactional`；先按账号判断重复（`ACCOUNT_EXISTS`），BCrypt 加密后创建 `account`（role=SELLER），再用 `SellerDomainService.create(account, name, phone, shopName)` 组装 `SellerInfo`（`name` / `phone` / `shopName` / `status=ENABLED`）并保存 `seller`，两次插入同事务提交或回滚；手机号唯一性由 `account.phone` 唯一索引兜底，重复时 `DuplicateKeyException` 转 409。
- 详情回填：`SellerDomainFacadeImpl.getById` 先调用 `SellerRepository.findById`（不存在抛 `SELLER_NOT_FOUND`），再通过 `AccountRepository.findById` 查询关联账号并把完整 `AccountInfo` 挂回 `Seller`；`getByAccountId` 同理。分页使用 `AccountRepository.findByIds` 一次批量查询、按 `accountId` 回填，避免 N+1。
- 分页：`SellerQueryFacadeImpl.page` → `SellerDomainFacadeImpl.page` → `SellerRepositoryImpl.page`；`keyword` 对 `name` / `phone` / `shopName` 模糊匹配，`status` 精确匹配，按 `id` 倒序；领域门面用 `AccountRepository.findByIds` 批量回填 `AccountInfo`，结果经 `SellerConverter` 转 `SellerResponse` 后由 Controller 转 VO，分页元数据 `total` / `page` / `size` 保持不变。
- 修改资料：`SellerCmdFacadeImpl.update` 把 `Consumer<Seller>` 交给 `SellerDomainFacade.update` 再进入 `SellerRepositoryImpl.update`；仓储先查 before、深拷贝 after，由 `SellerDomainService.updateProfile` 只修改非空字段，再对 `name` / `phone` / `shopName` / `status` 做字段 diff，只回写变化字段（无变化直接返回），最后 `getById` 重新查询并回填 `AccountInfo` 后返回。
- 启停：`SellerCmdFacadeImpl.updateStatus` 用 `UserStatusEnum.from` 校验状态（`null` 或未知值抛 `STATUS_INVALID`），经领域门面 `getById` 校验存在（同时回填账号信息）后，由 `SellerRepository.updateStatus` 只更新 `status` 和 `updated_at`。
- 权限：按 `SellerFacadeImpl` 现状与买家保持一致，暂未做“仅本人”或角色校验，任何有效 token 均可按 `sellerId` 操作；修改资料只更新 `seller` 表，不同步 `account` 表。这是示例简化。
- 实现状态：卖家注册、详情、分页、修改、启停均已实现（注册：`SellerCmdFacadeImpl.register`、`SellerDomainFacadeImpl.create`、`SellerRepositoryImpl.save`；详情：`SellerQueryFacadeImpl.detail`、`SellerDomainFacadeImpl.getById/getByAccountId`、`SellerRepositoryImpl.findById/findByAccountId`；分页：`SellerQueryFacadeImpl.page`、`SellerDomainFacadeImpl.page`、`SellerRepositoryImpl.page`；修改：`SellerCmdFacadeImpl.update`、`SellerDomainFacadeImpl.update`、`SellerRepositoryImpl.update`；启停：`SellerCmdFacadeImpl.updateStatus`、`SellerDomainFacadeImpl.updateStatus`、`SellerRepositoryImpl.updateStatus`）并已补充单元/集成测试。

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

- 单元：PasswordAbility、TokenAbility、AccountDomainService、各 Facade / Converter / Repository。
- 集成：注册买家（账号+买家落库）、登录成功/失败、token 拦截、账号/买家分页、账号启停与改密。
- 卖家注册、详情、分页、修改、启停均有单元/集成测试（`SellerCmdFacadeImplTest`、`SellerDomainFacadeImplTest`、`SellerRepositoryImplTest`、`SellerQueryFacadeImplTest`、`SellerRegisterIntegrationTest`、`SellerDuplicateRegisterIntegrationTest`、`SellerRegisterRollbackIntegrationTest`、`SellerDetailIntegrationTest`、`SellerPageIntegrationTest`、`SellerUpdateIntegrationTest`、`SellerStatusIntegrationTest`）。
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
- 已完成：账号全部接口（含分页、启停、改密）及对应单测/集成测试；买家全部接口（含分页、详情、修改、启停）；卖家注册（`SellerCmdFacadeImpl.register`、`SellerDomainFacadeImpl.create`、`SellerRepositoryImpl.save`）及对应单元/集成测试；卖家详情（`SellerQueryFacadeImpl.detail`、`SellerDomainFacadeImpl.getById/getByAccountId`、`SellerRepositoryImpl.findById/findByAccountId`）及对应单元/集成测试；卖家分页（`SellerQueryFacadeImpl.page`、`SellerDomainFacadeImpl.page`、`SellerRepositoryImpl.page`）及对应单元/集成测试；卖家资料修改（`SellerCmdFacadeImpl.update`、`SellerDomainFacadeImpl.update`、`SellerRepositoryImpl.update`）及对应单元/集成测试；卖家启停（`SellerCmdFacadeImpl.updateStatus`、`SellerDomainFacadeImpl.updateStatus`、`SellerRepositoryImpl.updateStatus`）及对应单元/集成测试。
- 待补：无（第一周要求的账号、买家、卖家接口及对应分层单元/集成测试均已完成；覆盖率收口按第 10 节目标继续提升）。
- 验收：Swagger/curl 可完成登录 → 查账号详情 → 注册买家 → 查买家详情 → 注册卖家 → 查卖家详情。
