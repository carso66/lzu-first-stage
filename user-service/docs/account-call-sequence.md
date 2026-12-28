# user-service 账号（Account）逐层调用时序

> 代码基准：当前仓库 `user-service`。
> HTTP 入口：`user-service-application/.../controller/AccountController.java`。
>
> 注意：`AccountFacade` 定义在 `user-service-client` 并标注了 `@FeignClient`，它是**跨服务调用的契约接口**；在 user-service 进程内没有注册 Feign 代理，`AccountController` 注入的实际 Bean 是 `user-service-application` 中的 `AccountFacadeImpl`。所以本服务内的调用链是 `AccountController → AccountFacadeImpl`。

## 1. 分层总览

| 顺序 | 层 | 类 / 接口 | 职责 |
|---|---|---|---|
| 1 | Controller | `AccountController` | HTTP 路由、`@Valid` 校验、VO → Request、Response → VO、`ResponseUtil.success` 包装 |
| 2 | 对外契约 | `AccountFacade`（client 模块） | 账号对外接口定义（其他服务通过 Feign 调用它） |
| 3 | 应用门面 | `AccountFacadeImpl` | 接收 Request，分派给命令/查询门面；启停、改密前用 `UserContextHolder` 做“仅本人”校验；包装 `ApiResponse` |
| 4 | 应用服务 | `AccountCmdFacadeImpl` / `AccountQueryFacadeImpl` | 写操作 / 读操作流程；命令侧组合领域门面、密码/Token 能力、短信能力 |
| 5 | 领域门面 | `AccountDomainFacadeImpl` | 加载账号聚合、存在性校验、密码校验流程、调用仓储 |
| 6 | 领域规则 | `AccountDomainService`（静态方法） | `normalizeAccount`、`assertEnabled`、`verifyPassword`、`changePassword`、`checkLogin` |
| 7 | 领域模型 | `Account`、`AccountInfo`、`Password`、`Phone`、`UserContext` | 聚合根、实体、值对象 |
| 8 | 领域能力端口 | `PasswordAbility`、`TokenAbility`、`SmsAbility` | 密码、Token、短信能力的领域抽象 |
| 9 | 仓储端口 | `AccountRepository`（domain 模块） | 按账号聚合读写持久化 |
| 10 | 仓储实现 | `AccountRepositoryImpl` + `AccountPOConverter` | 实现仓储端口：PO ↔ Domain，调用 Mapper |
| 11 | 持久化 | `AccountMapper`（MyBatis-Plus）、`AccountPO`、`account` 表 | SQL 执行，H2（local）/ MySQL |
| 12 | 能力实现 | `BCryptPasswordAbilityImpl`、`JwtTokenAbilityImpl`、`SmsAbilityImpl`、`SmsProxy` | 在 infrastructure-port 实现领域端口 |
| 横切 | 鉴权 / 异常 | `TokenInterceptor`、`UserContextHolder`、`GlobalExceptionHandler` | Bearer token 解析、ThreadLocal 上下文、异常转 `ApiResponse` |

```text
AccountController
  └─ AccountFacade（client 接口）/ AccountFacadeImpl（业务实现）
       ├─ AccountCmdFacadeImpl ── 写：login / create / updateStatus / changePassword / sendSmsCode
       │    ├─ AccountDomainFacadeImpl ── AccountRepository ── AccountRepositoryImpl ── AccountMapper ── DB
       │    ├─ AccountDomainService（静态领域规则）
       │    ├─ PasswordAbilityProvider ── BCryptPasswordAbilityImpl
       │    ├─ TokenAbilityProvider ── JwtTokenAbilityImpl
       │    └─ SmsAbility ── SmsAbilityImpl ── SmsProxy ── 外部短信服务
       └─ AccountQueryFacadeImpl ── 读：detail / page
            └─ AccountDomainFacadeImpl ── AccountRepository ── AccountRepositoryImpl ── AccountMapper ── DB
```

## 2. 进入 Controller 之前：TokenInterceptor

`WebMvcConfig` 把 `TokenInterceptor` 注册到 `/api/**`，并放行：

- `POST /api/accounts/login`
- `POST /api/accounts/sms-code`
- `POST /api/buyers/register`
- `POST /api/sellers/register`

其余账号接口（`create`、`detail`、`page`、`updateStatus`、`changePassword`）都会先执行 `TokenInterceptor.preHandle`：

1. 非 `OPTIONS` 请求必须带 `Authorization: Bearer <token>`；
2. 调用 `tokenAbilityProvider.getDefault().parse(token)`（当前是 `JwtTokenAbilityImpl`）得到 `UserContext`；
3. 写入 `UserContextHolder`（ThreadLocal）；
4. 解析失败直接写 `401` 并拦截；请求结束后 `afterCompletion` 清理 ThreadLocal。

## 3. 接口与当前实现状态

| 接口 | Controller 方法 | Facade 分派 | 应用服务 | 领域门面 | 当前状态 |
|---|---|---|---|---|---|
| `POST /api/accounts/create` | `create` | `AccountCmdFacade.create` | `AccountCmdFacadeImpl.create` | `getByAccount`、`create` | 已实现 |
| `POST /api/accounts/login` | `login` | `AccountCmdFacade.login` | `AccountCmdFacadeImpl.login` | `getByAccount` | 已实现 |
| `GET /api/accounts/{accountId}` | `detail` | `AccountQueryFacade.detail` | `AccountQueryFacadeImpl.detail` | `getById` | 已实现 |
| `GET /api/accounts/page` | `page` | `AccountQueryFacade.page` | `AccountQueryFacadeImpl.page` | `page` | 已实现 |
| `PUT /api/accounts/{accountId}/status` | `updateStatus` | `AccountCmdFacade.updateStatus` | `AccountCmdFacadeImpl.updateStatus` | `updateStatus` | 已实现 |
| `PUT /api/accounts/{accountId}/password` | `changePassword` | `AccountCmdFacade.changePassword` | `AccountCmdFacadeImpl.changePassword` | `changePassword` | 已实现 |
| `POST /api/accounts/sms-code` | `sendSmsCode` | `AccountCmdFacade.sendSmsCode` | `AccountCmdFacadeImpl.sendSmsCode` | 不经过领域层 | 已实现 |

> 启停和改密的“仅本人”校验在 `AccountFacadeImpl` 中已实现，通过后才会进入 `AccountCmdFacadeImpl`。

## 4. 各接口时序图

### 4.1 创建账号 `POST /api/accounts/create`（需 token）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant TI as TokenInterceptor
    participant TH as UserContextHolder
    participant Ctl as AccountController
    participant F as AccountFacadeImpl
    participant Cmd as AccountCmdFacadeImpl
    participant DF as AccountDomainFacadeImpl
    participant DS as AccountDomainService
    participant Repo as AccountRepositoryImpl
    participant M as AccountMapper
    participant DB as 数据库
    participant Pwd as BCryptPasswordAbilityImpl
    participant Conv as AccountConverter

    C->>TI: POST /api/accounts/create<br/>Authorization: Bearer xxx
    TI->>TI: tokenAbilityProvider.getDefault().parse(token)
    TI->>TH: set(userContext)
    TI->>Ctl: preHandle 返回 true，进入 Controller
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
        Cmd->>Cmd: new Account，组装 AccountInfo<br/>account、password、name、phone、status=ENABLED、role
        Cmd->>Pwd: passwordAbilityProvider.getDefault().encode(rawPassword)
        Pwd-->>Cmd: BCrypt hash
        Cmd->>DF: create(account)
        DF->>Repo: save(account)
        Repo->>Repo: AccountPOConverter.toPO(account)
        Repo->>M: insert(po)
        M->>DB: INSERT INTO account ...
        DB-->>M: 自增主键
        M-->>Repo: 影响行数，po.id 已回填
        Repo->>Repo: 回填 id / accountId / createdAt / updatedAt / version
        Repo-->>DF: Account
        DF-->>Cmd: Account
        Cmd->>Conv: toResponse(account)
        Conv-->>Cmd: AccountResponse（手机号脱敏）
        Cmd-->>F: AccountResponse
        F-->>Ctl: ApiResponse.success(AccountResponse)
        Ctl->>Ctl: AccountVOConverter.toVO(data)
        Ctl-->>C: ApiResponse«AccountResponseVO»
    end
    Note over TI: 请求结束 afterCompletion 清理 ThreadLocal
```

### 4.2 密码登录 `POST /api/accounts/login`（免鉴权）

`AccountCmdFacadeImpl` 通过 `PasswordAbilityProvider.getDefault()` 选中 `BCryptPasswordAbilityImpl`，通过 `TokenAbilityProvider.getDefault()` 选中 `JwtTokenAbilityImpl`。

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

    C->>Ctl: POST /api/accounts/login<br/>{account, password}
    Note over Ctl: /login 在拦截器白名单中，不经过 TokenInterceptor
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
    Cmd->>Pwd: passwordAbilityProvider.getDefault()
    Pwd-->>Cmd: BCryptPasswordAbilityImpl
    Cmd->>DS: checkLogin(account, rawPassword, passwordAbility)
    DS->>DS: assertEnabled（禁用则 ACCOUNT_DISABLED）
    DS->>DS: verifyPassword → Password.matches → BCrypt.matches
    DS-->>Cmd: 校验通过（否则 LOGIN_FAILED）
    Cmd->>Cmd: new UserContext(accountId, userId, role, name)
    Cmd->>Tok: tokenAbilityProvider.getDefault().issue(userContext)
    Tok-->>Cmd: JWT token
    Cmd-->>F: LoginResponse
    F-->>Ctl: ApiResponse.success(LoginResponse)
    Ctl->>Ctl: AccountVOConverter.toVO(data)
    Ctl-->>C: ApiResponse«LoginResponseVO»
```

### 4.3 查询账号详情 `GET /api/accounts/{accountId}`（需 token）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant TI as TokenInterceptor
    participant TH as UserContextHolder
    participant Tok as JwtTokenAbilityImpl
    participant Ctl as AccountController
    participant F as AccountFacadeImpl
    participant Q as AccountQueryFacadeImpl
    participant DF as AccountDomainFacadeImpl
    participant Repo as AccountRepositoryImpl
    participant M as AccountMapper
    participant DB as 数据库

    C->>TI: GET /api/accounts/{accountId}<br/>Authorization: Bearer xxx
    TI->>Tok: tokenAbilityProvider.getDefault().parse(token)
    Tok-->>TI: UserContext
    TI->>TH: set(userContext)
    TI->>Ctl: preHandle 返回 true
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
    Note over TI: 请求结束 afterCompletion 清理 ThreadLocal
```

### 4.4 分页查询 `GET /api/accounts/page`（需 token）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant TI as TokenInterceptor
    participant Ctl as AccountController
    participant F as AccountFacadeImpl
    participant Q as AccountQueryFacadeImpl
    participant DF as AccountDomainFacadeImpl
    participant Repo as AccountRepositoryImpl
    participant M as AccountMapper
    participant DB as 数据库

    C->>TI: GET /api/accounts/page?page=1&size=10&keyword=&status=
    TI->>TI: 解析 Bearer token 并写入 UserContextHolder
    TI->>Ctl: 放行
    Ctl->>F: page(page, size, keyword, status)
    F->>Q: page(page, size, keyword, status)
    Q->>DF: page(page, size, keyword, status)
    DF->>Repo: page(page, size, keyword, status)
    Repo->>Repo: LambdaQueryWrapper：<br/>keyword 模糊匹配 account / name<br/>status 精确匹配，id 倒序
    Repo->>M: selectPage(new Page(page, size), wrapper)
    M->>DB: SELECT ... LIMIT ...
    DB-->>M: Page«AccountPO»
    M-->>Repo: Page«AccountPO»
    Repo->>Repo: AccountPOConverter.toDomain 逐条转换
    Repo-->>DF: PageResult«Account»
    DF-->>Q: PageResult«Account»
    Q->>Q: AccountConverter.toResponse 逐条转换
    Q-->>F: PageResult«AccountResponse»
    F-->>Ctl: ApiResponse.success(PageResult«AccountResponse»)
    Ctl->>Ctl: toVOPage → AccountVOConverter.toVO 逐条转换
    Ctl-->>C: ApiResponse«PageResult«AccountResponseVO»»
```

### 4.5 启停账号 `PUT /api/accounts/{accountId}/status`（需 token）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant TI as TokenInterceptor
    participant TH as UserContextHolder
    participant Ctl as AccountController
    participant F as AccountFacadeImpl
    participant Cmd as AccountCmdFacadeImpl
    participant DF as AccountDomainFacadeImpl
    participant Repo as AccountRepositoryImpl
    participant M as AccountMapper
    participant DB as 数据库

    C->>TI: PUT /api/accounts/{accountId}/status
    TI->>TI: 解析 token → UserContext
    TI->>TH: set(userContext)
    TI->>Ctl: 放行
    Ctl->>Ctl: AccountRequestConverter.toRequest(vo)
    Ctl->>F: updateStatus(accountId, UpdateStatusRequest)
    F->>TH: get()
    TH-->>F: 当前 UserContext
    alt current == null
        F-->>Ctl: 抛 BizException(UNAUTHORIZED)
    else accountId 与当前登录人不一致
        F-->>Ctl: 抛 BizException(ONLY_OPERATE_SELF_ACCOUNT)
    else 本人
        F->>Cmd: updateStatus(accountId, request.status)
        Cmd->>Cmd: UserStatusEnum.from(status)
        Cmd->>DF: updateStatus(accountId, userStatus)
        DF->>DF: getById(id) 校验存在
        DF->>Repo: updateStatus(id, status)
        Repo->>Repo: AccountPO 只填 id / status / updatedAt
        Repo->>M: updateById(po)
        M->>DB: UPDATE account SET status=?, updated_at=? WHERE id=?
        DB-->>M: 影响行数
        M-->>Repo: 影响行数
        Repo-->>DF: void
        DF-->>Cmd: void
        Cmd-->>F: void
        F-->>Ctl: ApiResponse.success()
        Ctl-->>C: ApiResponse«Void»
    end
```

### 4.6 修改密码 `PUT /api/accounts/{accountId}/password`（需 token）

```mermaid
sequenceDiagram
    autonumber
    actor C as 客户端
    participant TI as TokenInterceptor
    participant TH as UserContextHolder
    participant Ctl as AccountController
    participant F as AccountFacadeImpl
    participant Cmd as AccountCmdFacadeImpl
    participant Pwd as BCryptPasswordAbilityImpl
    participant DF as AccountDomainFacadeImpl
    participant DS as AccountDomainService
    participant Repo as AccountRepositoryImpl
    participant M as AccountMapper
    participant DB as 数据库

    C->>TI: PUT /api/accounts/{accountId}/password
    TI->>TH: 解析 token → set(UserContext)
    TI->>Ctl: 放行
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
        DB-->>M: AccountPO
        M-->>Repo: AccountPO
        Repo-->>DF: Optional«Account»
        DF->>DF: 不存在则抛 ACCOUNT_NOT_FOUND
        DF->>DS: verifyPassword(account, oldPassword, passwordAbility)
        Note over DS: 原密码不匹配时由领域门面转为 PASSWORD_ERROR
        DS-->>DF: 通过
        DF->>DS: changePassword(account, newPassword, passwordAbility)
        DS->>Pwd: encode(newPassword)
        Pwd-->>DS: BCrypt hash
        DS-->>DF: 写入 AccountInfo.password
        DF->>Repo: updatePassword(id, hash)
        Repo->>M: updateById(PO 只填 id / passwordHash / updatedAt)
        M->>DB: UPDATE account SET password_hash=?, updated_at=? WHERE id=?
        DB-->>M: 影响行数
        M-->>Repo: 影响行数
        Repo-->>DF: void
        DF-->>Cmd: void
        Cmd-->>F: void
        F-->>Ctl: ApiResponse.success()
        Ctl-->>C: ApiResponse«Void»
    end
```

### 4.7 发送短信验证码 `POST /api/accounts/sms-code`（免鉴权）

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

    C->>Ctl: POST /api/accounts/sms-code<br/>{phone}
    Note over Ctl: /sms-code 在拦截器白名单中，免鉴权
    Ctl->>Ctl: AccountRequestConverter.toRequest(vo)
    Ctl->>F: sendSmsCode(SmsCodeRequest)
    F->>Cmd: sendSmsCode(request)
    Cmd->>Sms: sendCode(phone)
    Sms->>Sms: new SmsSendRequest(phone)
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
    Cmd->>Cmd: 组装 SmsCodeResponse
    Cmd-->>F: SmsCodeResponse
    F-->>Ctl: ApiResponse.success(SmsCodeResponse)
    Ctl->>Ctl: AccountVOConverter.toVO(data)
    Ctl-->>C: ApiResponse«SmsCodeResponseVO»
```

## 5. 返回路径与异常处理

- **成功返回**：`AccountRepositoryImpl` 把 `AccountPO` 转成领域 `Account`（`AccountPOConverter`）→ 领域门面返回聚合 → 应用服务用 `AccountConverter` 转成 `AccountResponse`（手机号脱敏、状态码、角色名）→ `AccountFacadeImpl` 用 `ResponseUtil.success` 包装 → `AccountController` 再用 `AccountVOConverter` 转成 VO 并返回。
- **异常**：`AccountDomainService` / 各门面 / 仓储抛出的 `BizException` 由 `GlobalExceptionHandler` 统一转为 `ApiResponse`，并映射 HTTP 状态：`UNAUTHORIZED`/`LOGIN_FAILED` → 401，`ACCOUNT_DISABLED` 等 → 403，`NOT_FOUND` → 404，`ACCOUNT_EXISTS` / `DUPLICATE_ACCOUNT_OR_PHONE` 等 → 409，其余业务错误 → 400。注意：`ACCOUNT_NOT_FOUND`（1013）目前没有在 `toStatus` 中单独映射，会走默认的 400。
- **覆盖字段局部更新**：`AccountRepositoryImpl.updateStatus` 只填 `id`/`status`/`updatedAt`，`updatePassword` 只填 `id`/`passwordHash`/`updatedAt`，避免整对象覆盖。
