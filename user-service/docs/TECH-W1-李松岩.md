# 【技术方案】第一阶段训练 用户服务 V1.0

## 文档变更日志

| 日期 | 版本 | 改动人 | 内容 |
|---|---|---|---|
| 2026-11-28 | 1.0.0 | 训练项目组 | 初始化 |
| 2026-12-08 | 1.1.0 | 李松岩 | 对照接口设计补全时序图，对照 UserServiceErrorCode 补全错误码 |
| 2026-12-11 | 1.2.0 | 李松岩 | 同步 W1 接口和乐观锁的实现状态，明确账号接口的 HTTP 状态码差异 |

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

当前工作区已实现 W1 的九个接口，涵盖账号分页、启停和改密，买家分页，以及卖家注册、详情、分页、资料修改和启停。第 14 节记录课程下发时的作业范围。

账号详情、启停和改密时序按当前工作区的 HTTP 状态码标注，验收差异见 §6.3。更新时的版本校验与冲突处理见 §8.6。

### 鉴权与响应约定

登录、短信验证码、买家注册和卖家注册直接进入 Controller。其他接口共用下图的鉴权流程，后续各图从鉴权成功后开始。Controller 校验请求 VO，校验失败返回 HTTP 400 `PARAM_ERROR`，通过后将 VO 转为门面请求。Controller 将门面结果转换为响应 VO，成功响应统一包装为 `ApiResponse`。业务异常由 `GlobalExceptionHandler` 转成 HTTP 响应，各图简写了异常传播和响应包装。

```mermaid
sequenceDiagram
    actor Client as 调用方
    participant MVC as Spring MVC
    Client->>MVC: 请求受保护的接口
    MVC->>TokenInterceptor: preHandle
    opt 有 Bearer Token
        TokenInterceptor->>TokenAbility: parse(token)
        TokenAbility-->>TokenInterceptor: 返回 UserContext 或抛出解析异常
    end
    alt Token 缺失、无效或过期
        TokenInterceptor-->>MVC: 写入 HTTP 401 UNAUTHORIZED，返回 false
        MVC-->>Client: HTTP 401 UNAUTHORIZED
    else Token 校验成功
        TokenInterceptor->>UserContextHolder: set(context)
        TokenInterceptor-->>MVC: 返回 true
        MVC->>Controller: 执行接口
        Controller-->>MVC: 返回结果或抛出异常
        MVC-->>Client: 接口响应
        MVC->>TokenInterceptor: afterCompletion
        TokenInterceptor->>UserContextHolder: clear()
    end
```

### 6.1 登录

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>AccountController: POST /api/accounts/login
    AccountController->>AccountFacade: login(request)
    AccountFacade->>AccountCmdFacade: login(request)
    AccountCmdFacade->>AccountDomainService: normalizeAccount(account)
    AccountCmdFacade->>AccountDomainFacade: getByAccount(account)
    AccountDomainFacade->>AccountRepository: findByAccount(account)
    AccountCmdFacade->>AccountDomainService: checkLogin(account, password, passwordAbility)
    alt 账号不存在
        AccountController-->>Client: HTTP 401 LOGIN_FAILED
    else 账号已禁用
        AccountController-->>Client: HTTP 403 ACCOUNT_DISABLED
    else 账号已启用
        AccountDomainService->>PasswordAbility: matches(rawPassword, hash)，通过 Password 值对象调用
        alt 密码错误
            AccountController-->>Client: HTTP 401 LOGIN_FAILED
        else 密码正确
            alt 账号角色为 BUYER
                AccountCmdFacade->>BuyerDomainFacade: getByAccountId(accountId)，取得 buyerId
            else 账号角色为 SELLER
                AccountCmdFacade->>SellerDomainFacade: getByAccountId(accountId)，取得 sellerId
            end
            alt 角色档案存在
                AccountCmdFacade->>TokenAbility: issue(UserContext)，使用角色档案 ID 作为 userId
                AccountCmdFacade-->>AccountFacade: LoginResponse
                AccountFacade-->>AccountController: ApiResponse
                AccountController-->>Client: token、accountId、userId、role、name
            else 角色档案缺失
                AccountController-->>Client: HTTP 404 BUYER_NOT_FOUND 或 SELLER_NOT_FOUND
            end
        end
    end
```

### 6.2 注册买家

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>BuyerController: POST /api/buyers/register
    BuyerController->>BuyerFacade: register(request)
    BuyerFacade->>BuyerCmdFacade: register(request)
    rect rgb(228, 237, 251)
        Note right of BuyerCmdFacade: register 的 @Transactional 本地事务开始
        BuyerCmdFacade->>AccountDomainFacade: getByAccount(account)
        AccountDomainFacade->>AccountRepository: findByAccount(account)
        alt 账号已存在
            BuyerCmdFacade->>BuyerCmdFacade: 抛出 ACCOUNT_EXISTS，回滚
        else 账号可用
            BuyerCmdFacade->>PasswordAbility: encode(password)
            BuyerCmdFacade->>AccountDomainFacade: create(account)，角色为 BUYER
            AccountDomainFacade->>AccountRepository: save(account)
            opt 账号写入成功
                AccountRepository-->>AccountDomainFacade: savedAccount，已回填 ID
                AccountDomainFacade-->>BuyerCmdFacade: savedAccount
                BuyerCmdFacade->>BuyerDomainService: create(savedAccount, name, phone)
                BuyerCmdFacade->>BuyerDomainFacade: create(buyer)
                BuyerDomainFacade->>BuyerRepository: save(buyer)
            end
            alt 两次写入均成功
                BuyerCmdFacade->>BuyerConverter: toResponse，手机号脱敏
                Note right of BuyerCmdFacade: 提交事务
            else 任一写入抛出运行时异常
                Note right of BuyerCmdFacade: 回滚事务，撤销本次注册的写入
            end
        end
    end
    alt 事务提交成功
        BuyerController-->>Client: ApiResponse 包装的 BuyerResponseVO
    else 账号已存在
        BuyerController-->>Client: HTTP 409 ACCOUNT_EXISTS
    else 写入触发账号或手机号唯一约束
        BuyerController-->>Client: HTTP 409 DUPLICATE_ACCOUNT_OR_PHONE
    else 其他失败
        BuyerController-->>Client: 由 GlobalExceptionHandler 返回对应错误
    end
```

### 6.3 账号／买家详情

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>AccountController: GET /api/accounts/{accountId}
    AccountController->>AccountFacade: detail(accountId)
    AccountFacade->>AccountQueryFacade: detail(accountId)
    AccountQueryFacade->>AccountDomainFacade: getById(accountId)
    AccountDomainFacade->>AccountRepository: findById(accountId)
    alt 账号不存在
        AccountController-->>Client: HTTP 400 ACCOUNT_NOT_FOUND
    else 账号存在
        AccountQueryFacade->>AccountConverter: toResponse，手机号脱敏
        AccountController-->>Client: ApiResponse 包装的 AccountResponseVO
    end
```

**账号接口的 HTTP 状态码差异**

| 场景 | 业务错误码 | 当前 HTTP 状态码 | 验收或规范要求 |
|---|---|---|---|
| 查询账号详情时账号不存在，或通过本人校验后启停、改密时账号不存在（§6.3、§6.7、§6.8） | `ACCOUNT_NOT_FOUND` | `400` | `404` |
| 启停非本人账号（§6.7） | `ONLY_OPERATE_SELF_ACCOUNT` | `400` | `403` |
| 修改非本人账号的密码（§6.8） | `ONLY_MODIFY_SELF_PASSWORD` | `400` | `403` |

当前 `GlobalExceptionHandler` 将这三个业务码映射为 HTTP `400`。PRD 要求查询不存在的编号时提示资源不存在，课程 W1 的 S3 提测要求明确此查询场景返回 HTTP `404`。仓库工程规范（`AGENTS.md` §4）规定资源不存在返回 `404`，无权限返回 `403`。[PRD 业务验收标准](PRD.md#六业务验收标准) · [课程 W1 提测要求](../../course/weeks/W1-用户域与数据库基础.md)

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>BuyerController: GET /api/buyers/{buyerId}
    BuyerController->>BuyerFacade: detail(buyerId)
    BuyerFacade->>BuyerQueryFacade: detail(buyerId)
    BuyerQueryFacade->>BuyerDomainFacade: getById(buyerId)
    BuyerDomainFacade->>BuyerRepository: findById(buyerId)
    alt 买家不存在
        BuyerController-->>Client: HTTP 404 BUYER_NOT_FOUND
    else 买家存在
        opt 有关联账号 ID
            BuyerDomainFacade->>AccountRepository: findById(accountId)
            Note right of BuyerDomainFacade: 查到账号时回填 AccountInfo
        end
        BuyerQueryFacade->>BuyerConverter: toResponse，手机号脱敏
        BuyerController-->>Client: ApiResponse 包装的 BuyerResponseVO
    end
```

### 6.4 创建账号

调用方携带有效凭证，在请求体中指定新账号的 `role`。创建卖家账号时，`shopName` 必填。账号和对应档案在同一事务内创建，均默认启用。

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>AccountController: POST /api/accounts/create
    AccountController->>AccountFacade: create(request)
    AccountFacade->>AccountCmdFacade: create(request)
    AccountCmdFacade->>UserTypeEnum: from(role)
    break 角色非法或卖家缺少店铺名称
        AccountController-->>Client: HTTP 400 ROLE_INVALID 或 PARAM_ERROR
    end
    AccountCmdFacade->>AccountDomainFacade: getByAccount(account)
    AccountDomainFacade->>AccountRepository: findByAccount(account)
    alt 账号已存在
        AccountController-->>Client: HTTP 409 ACCOUNT_EXISTS
    else 账号可用
        AccountCmdFacade->>PasswordAbility: encode(password)
        rect rgb(228, 237, 251)
            AccountCmdFacade->>AccountDomainFacade: create(account)
            AccountDomainFacade->>AccountRepository: save(account)
            alt BUYER
                AccountCmdFacade->>BuyerDomainFacade: create(buyer)
            else SELLER
                AccountCmdFacade->>SellerDomainFacade: create(seller)
            end
            Note over AccountCmdFacade,AccountRepository: 账号和角色档案全部写入成功才提交，任一写入失败则回滚
        end
        AccountCmdFacade->>AccountConverter: toResponse，手机号脱敏
        AccountController-->>Client: ApiResponse 包装的 AccountResponseVO
    end
```

### 6.5 发送短信验证码

```mermaid
sequenceDiagram
    actor Client as 调用方
    participant AccountController
    participant AccountFacade
    participant AccountCmdFacade
    participant SmsAbilityImpl
    participant SmsProxy
    participant SmsService as 外部短信示例服务
    Client->>AccountController: POST /api/accounts/sms-code
    AccountController->>AccountFacade: sendSmsCode(request)
    AccountFacade->>AccountCmdFacade: sendSmsCode(request)
    AccountCmdFacade->>SmsAbilityImpl: sendCode(phone)
    SmsAbilityImpl->>SmsProxy: send(request)
    SmsProxy->>SmsService: HTTP POST
    alt 外部调用成功
        SmsService-->>SmsProxy: 响应
    else 外部调用抛出异常
        SmsProxy->>SmsProxy: 构造 mock 验证码响应
    end
    SmsProxy-->>SmsAbilityImpl: 短信响应
    SmsAbilityImpl-->>AccountCmdFacade: code
    AccountController-->>Client: ApiResponse 包装的 SmsCodeResponseVO
```

### 6.6 账号分页

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>AccountController: GET /api/accounts/page
    AccountController->>AccountFacade: page(page, size, keyword, status)
    AccountFacade->>AccountQueryFacade: page(...)
    AccountQueryFacade->>AccountDomainFacade: page(...)
    AccountDomainFacade->>AccountRepository: page(...)
    AccountRepository-->>AccountDomainFacade: 分页结果
    AccountQueryFacade->>AccountConverter: 逐条 toResponse，手机号脱敏
    AccountController-->>Client: ApiResponse 分页响应，列表元素为 AccountResponseVO
```

### 6.7 启停账号

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>AccountController: PUT /api/accounts/{accountId}/status
    AccountController->>AccountFacade: updateStatus(accountId, request)
    AccountFacade->>UserContextHolder: get()
    alt 非本人账号
        AccountController-->>Client: HTTP 400 ONLY_OPERATE_SELF_ACCOUNT
    else 本人账号
        AccountFacade->>AccountCmdFacade: updateStatus(accountId, status)
        AccountCmdFacade->>UserStatusEnum: from(status)
        alt 状态非法
            AccountController-->>Client: HTTP 400 STATUS_INVALID
        else 状态合法
            AccountCmdFacade->>AccountDomainFacade: updateStatus(accountId, status)
            AccountDomainFacade->>AccountDomainFacade: getById(accountId)
            AccountDomainFacade->>AccountRepository: findById(accountId)
            alt 账号不存在
                AccountController-->>Client: HTTP 400 ACCOUNT_NOT_FOUND
            else 账号存在
                Note right of AccountDomainFacade: 以查出的 version 作为 expectedVersion
                AccountDomainFacade->>AccountRepository: updateStatus(accountId, status, expectedVersion)
                Note right of AccountRepository: 按 ID 和预期版本更新状态，同时递增 version
                AccountRepository-->>AccountDomainFacade: 影响行数
                alt 影响 1 行
                    AccountController-->>Client: ApiResponse
                else 影响 0 行
                    AccountController-->>Client: HTTP 409 CONFLICT
                end
            end
        end
    end
```

### 6.8 修改密码

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>AccountController: PUT /api/accounts/{accountId}/password
    AccountController->>AccountFacade: changePassword(accountId, request)
    AccountFacade->>UserContextHolder: get()
    alt 非本人账号
        AccountController-->>Client: HTTP 400 ONLY_MODIFY_SELF_PASSWORD
    else 本人账号
        AccountFacade->>AccountCmdFacade: changePassword(accountId, request)
        AccountCmdFacade->>PasswordAbilityProvider: getDefault()
        AccountCmdFacade->>AccountDomainFacade: changePassword(accountId, oldPassword, newPassword, passwordAbility)
        AccountDomainFacade->>AccountDomainFacade: getById(accountId)
        AccountDomainFacade->>AccountRepository: findById(accountId)
        alt 账号不存在
            AccountController-->>Client: HTTP 400 ACCOUNT_NOT_FOUND
        else 账号存在
            Note right of AccountDomainFacade: 以查出的 version 作为 expectedVersion
            AccountDomainFacade->>AccountDomainService: verifyPassword(account, oldPassword, passwordAbility)
            alt 原密码错误
                AccountController-->>Client: HTTP 400 PASSWORD_ERROR
            else 原密码正确
                AccountDomainFacade->>AccountDomainService: changePassword(account, newPassword, passwordAbility)
                AccountDomainService->>PasswordAbility: encode(newPassword)
                AccountDomainFacade->>AccountRepository: updatePassword(accountId, passwordHash, expectedVersion)
                Note right of AccountRepository: 按 ID 和预期版本更新哈希，同时递增 version
                AccountRepository-->>AccountDomainFacade: 影响行数
                alt 影响 1 行
                    AccountController-->>Client: ApiResponse
                else 影响 0 行
                    AccountController-->>Client: HTTP 409 CONFLICT
                end
            end
        end
    end
```

### 6.9 买家分页

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>BuyerController: GET /api/buyers/page
    BuyerController->>BuyerFacade: page(page, size, keyword, status)
    BuyerFacade->>BuyerQueryFacade: page(...)
    BuyerQueryFacade->>BuyerDomainFacade: page(...)
    BuyerDomainFacade->>BuyerRepository: page(...)
    BuyerRepository-->>BuyerDomainFacade: 分页结果
    opt 本页包含关联账号 ID
        BuyerDomainFacade->>AccountRepository: findByIds(accountIds)
        Note right of BuyerDomainFacade: 批量回填 AccountInfo
    end
    BuyerQueryFacade->>BuyerConverter: 逐条 toResponse，手机号脱敏
    BuyerController-->>Client: ApiResponse 分页响应，列表元素为 BuyerResponseVO
```

### 6.10 修改买家

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>BuyerController: PUT /api/buyers/{buyerId}
    BuyerController->>BuyerFacade: update(buyerId, request)
    BuyerFacade->>BuyerCmdFacade: update(buyerId, request)
    BuyerCmdFacade->>BuyerDomainFacade: update(buyerId, consumer)
    BuyerDomainFacade->>BuyerRepository: update(buyerId, consumer)
    BuyerRepository->>BuyerRepository: findById(buyerId)
    alt 买家不存在
        BuyerController-->>Client: HTTP 404 BUYER_NOT_FOUND
    else 买家存在
        Note right of BuyerRepository: 以原记录的 version 作为 expectedVersion
        BuyerRepository->>BuyerDomainService: Consumer 回调 updateProfile
        alt 合作状态非法
            BuyerController-->>Client: HTTP 400 COOPERATION_STATUS_INVALID
        else 校验通过
            opt 有字段变化
                BuyerRepository->>BuyerRepository: 按 ID 和预期版本局部更新，同时递增 version
            end
            alt 执行了更新且影响 0 行
                BuyerController-->>Client: HTTP 409 CONFLICT
            else 更新成功或无需写入
                BuyerCmdFacade->>BuyerDomainFacade: getById(buyerId)，复用 6.3 的查询与回填
                BuyerCmdFacade->>BuyerConverter: toResponse，手机号脱敏
                BuyerController-->>Client: ApiResponse 包装的 BuyerResponseVO
            end
        end
    end
```

### 6.11 启停买家

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>BuyerController: PUT /api/buyers/{buyerId}/status
    BuyerController->>BuyerFacade: updateStatus(buyerId, request)
    BuyerFacade->>BuyerCmdFacade: updateStatus(buyerId, status)
    BuyerCmdFacade->>UserStatusEnum: from(status)
    alt 状态非法
        BuyerController-->>Client: HTTP 400 STATUS_INVALID
    else 状态合法
        BuyerCmdFacade->>BuyerDomainFacade: updateStatus(buyerId, status)
        BuyerDomainFacade->>BuyerDomainFacade: getById(buyerId)，复用详情的查询与回填
        alt 买家不存在
            BuyerController-->>Client: HTTP 404 BUYER_NOT_FOUND
        else 买家存在
            Note right of BuyerDomainFacade: 以查出的 version 作为 expectedVersion
            BuyerDomainFacade->>BuyerRepository: updateStatus(buyerId, status, expectedVersion)
            Note right of BuyerRepository: 按 ID 和预期版本更新状态，同时递增 version
            BuyerRepository-->>BuyerDomainFacade: 影响行数
            alt 影响 1 行
                BuyerController-->>Client: ApiResponse
            else 影响 0 行
                BuyerController-->>Client: HTTP 409 CONFLICT
            end
        end
    end
```

### 6.12 注册卖家

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>SellerController: POST /api/sellers/register
    SellerController->>SellerFacade: register(request)
    SellerFacade->>SellerCmdFacade: register(request)
    rect rgb(228, 237, 251)
        Note right of SellerCmdFacade: register 的 @Transactional 本地事务开始
        SellerCmdFacade->>AccountDomainFacade: getByAccount(account)
        AccountDomainFacade->>AccountRepository: findByAccount(account)
        alt 账号已存在
            SellerCmdFacade->>SellerCmdFacade: 抛出 ACCOUNT_EXISTS，回滚
        else 账号可用
            SellerCmdFacade->>PasswordAbility: encode(password)
            SellerCmdFacade->>AccountDomainFacade: create(account)，角色为 SELLER
            AccountDomainFacade->>AccountRepository: save(account)
            opt 账号写入成功
                AccountRepository-->>AccountDomainFacade: savedAccount，已回填 ID
                AccountDomainFacade-->>SellerCmdFacade: savedAccount
                SellerCmdFacade->>SellerDomainService: create(savedAccount, name, phone, shopName)
                SellerCmdFacade->>SellerDomainFacade: create(seller)
                SellerDomainFacade->>SellerRepository: save(seller)
            end
            alt 两次写入均成功
                SellerCmdFacade->>SellerConverter: toResponse，手机号脱敏
                Note right of SellerCmdFacade: 提交事务
            else 任一写入抛出运行时异常
                Note right of SellerCmdFacade: 回滚事务，撤销本次注册的写入
            end
        end
    end
    alt 事务提交成功
        SellerController-->>Client: ApiResponse 包装的 SellerResponseVO
    else 账号已存在
        SellerController-->>Client: HTTP 409 ACCOUNT_EXISTS
    else 写入触发账号或手机号唯一约束
        SellerController-->>Client: HTTP 409 DUPLICATE_ACCOUNT_OR_PHONE
    else 其他失败
        SellerController-->>Client: 由 GlobalExceptionHandler 返回对应错误
    end
```

### 6.13 卖家详情

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>SellerController: GET /api/sellers/{sellerId}
    SellerController->>SellerFacade: detail(sellerId)
    SellerFacade->>SellerQueryFacade: detail(sellerId)
    SellerQueryFacade->>SellerDomainFacade: getById(sellerId)
    SellerDomainFacade->>SellerRepository: findById(sellerId)
    alt 卖家不存在
        SellerController-->>Client: HTTP 404 SELLER_NOT_FOUND
    else 卖家存在
        opt 有关联账号 ID
            SellerDomainFacade->>AccountRepository: findById(accountId)
            Note right of SellerDomainFacade: 查到账号时回填 AccountInfo
        end
        SellerQueryFacade->>SellerConverter: toResponse，手机号脱敏
        SellerController-->>Client: ApiResponse 包装的 SellerResponseVO
    end
```

### 6.14 卖家分页

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>SellerController: GET /api/sellers/page
    SellerController->>SellerFacade: page(page, size, keyword, status)
    SellerFacade->>SellerQueryFacade: page(...)
    SellerQueryFacade->>SellerDomainFacade: page(...)
    SellerDomainFacade->>SellerRepository: page(...)
    SellerRepository-->>SellerDomainFacade: 分页结果
    opt 本页包含关联账号 ID
        SellerDomainFacade->>AccountRepository: findByIds(accountIds)
        Note right of SellerDomainFacade: 批量回填 AccountInfo
    end
    SellerQueryFacade->>SellerConverter: 逐条 toResponse，手机号脱敏
    SellerController-->>Client: ApiResponse 分页响应，列表元素为 SellerResponseVO
```

### 6.15 修改卖家

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>SellerController: PUT /api/sellers/{sellerId}
    SellerController->>SellerFacade: update(sellerId, request)
    SellerFacade->>SellerCmdFacade: update(sellerId, request)
    SellerCmdFacade->>SellerDomainFacade: update(sellerId, consumer)
    SellerDomainFacade->>SellerRepository: update(sellerId, consumer)
    SellerRepository->>SellerRepository: findById(sellerId)
    alt 卖家不存在
        SellerController-->>Client: HTTP 404 SELLER_NOT_FOUND
    else 卖家存在
        Note right of SellerRepository: 以原记录的 version 作为 expectedVersion
        SellerRepository->>SellerDomainService: Consumer 回调 updateProfile
        opt 有字段变化
            SellerRepository->>SellerRepository: 按 ID 和预期版本局部更新，同时递增 version
        end
        alt 执行了更新且影响 0 行
            SellerController-->>Client: HTTP 409 CONFLICT
        else 更新成功或无需写入
            SellerCmdFacade->>SellerDomainFacade: getById(sellerId)，复用 6.13 的查询与回填
            SellerCmdFacade->>SellerConverter: toResponse，手机号脱敏
            SellerController-->>Client: ApiResponse 包装的 SellerResponseVO
        end
    end
```

### 6.16 启停卖家

```mermaid
sequenceDiagram
    actor Client as 调用方
    Client->>SellerController: PUT /api/sellers/{sellerId}/status
    SellerController->>SellerFacade: updateStatus(sellerId, request)
    SellerFacade->>SellerCmdFacade: updateStatus(sellerId, status)
    SellerCmdFacade->>UserStatusEnum: from(status)
    alt 状态非法
        SellerController-->>Client: HTTP 400 STATUS_INVALID
    else 状态合法
        SellerCmdFacade->>SellerDomainFacade: updateStatus(sellerId, status)
        SellerDomainFacade->>SellerDomainFacade: getById(sellerId)，复用详情的查询与回填
        alt 卖家不存在
            SellerController-->>Client: HTTP 404 SELLER_NOT_FOUND
        else 卖家存在
            Note right of SellerDomainFacade: 以查出的 version 作为 expectedVersion
            SellerDomainFacade->>SellerRepository: updateStatus(sellerId, status, expectedVersion)
            Note right of SellerRepository: 按 ID 和预期版本更新状态，同时递增 version
            SellerRepository-->>SellerDomainFacade: 影响行数
            alt 影响 1 行
                SellerController-->>Client: ApiResponse
            else 影响 0 行
                SellerController-->>Client: HTTP 409 CONFLICT
            end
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

- JWT 使用 HS256，`sub` 保存 `accountId`，`userId` 保存当前角色的档案主键（`BUYER` 为 `buyerId`，`SELLER` 为 `sellerId`）。载荷还包含 `role`、`name`、`iat` 和 `exp`。登录响应中的两个 ID 与 JWT 一致。
- 本地密钥在 bootstrap-local.yml 中配置。dev 从 Nacos 或部署环境传入，至少 32 字节。
- TokenAbility 接口在 domain/ability/token；JwtTokenAbilityImpl 实现在 infrastructure-port/ability/token。
- TokenInterceptor 拦截 `/api/**` 并校验 Authorization: Bearer；白名单：登录（`/api/accounts/login`）、短信验证码（`/api/accounts/sms-code`）、买家注册（`/api/buyers/register`）、卖家注册（`/api/sellers/register`）；健康检查、Swagger、H2 console 不在 `/api/**` 下默认放行。
- UserContext 是 account 值对象；UserContextHolder 使用 ThreadLocal，afterCompletion 清理。

### 8.3 事务

- 建号和买家/卖家自主注册均在 `CmdFacadeImpl` 的同一 `@Transactional` 方法内写入 Account 与 Buyer/Seller。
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

### 8.6 更新操作的并发控制

当前工作区的账号改密和启停、买家和卖家资料修改及启停，均使用各自表中的 `version` 字段实现乐观锁。

1. 在本次请求读取待更新记录时，取其 `version` 作为 `expectedVersion`。改密使用同一次读取的密码哈希验旧密码。资料修改继续用 `Consumer` 计算差异，没有变化时跳过写入。
2. 仓储在一条 SQL 中完成条件更新。用 `WHERE id = :id AND version = :expectedVersion` 比较数据库当前版本与预期版本，仅更新目标字段及 `updated_at`，并同时执行 `version = version + 1`。同一行的其他写入路径也要遵守版本校验与递增规则，避免绕开保护。
3. 更新影响 1 行表示成功。已读到记录后，条件更新影响 0 行表示当前记录已无法匹配，返回 HTTP 409 `CONFLICT`。调用方重新读取并确认后再发起请求，改密时重新验证旧密码。首次查询不存在时沿用各接口的不存在分支。

例如，两个改密请求都读到版本 5 并通过旧密码校验，先写入的请求把版本更新到 6，另一个请求按版本 5 更新时影响 0 行。单行的条件判断和写入由同一条 SQL 原子完成。

这里的预期版本来自服务端在本次更新请求里的查询，保护查询到写入之间的并发窗口。若还要防止用户提交过期表单，详情接口需要返回版本，修改请求也需要携带打开表单时读到的版本。

## 9. 错误码

| code | 枚举 | 说明 |
|---|---|---|
| 0 | SUCCESS | 成功 |
| 400 | PARAM_ERROR | 参数错误 |
| 401 | UNAUTHORIZED | 未登录或登录已过期 |
| 403 | FORBIDDEN | 无权限 |
| 404 | NOT_FOUND | 资源不存在 |
| 409 | CONFLICT | 资源冲突 |
| 500 | INTERNAL_ERROR | 系统异常 |
| 1001 | ACCOUNT_EXISTS | 账号已存在 |
| 1002 | LOGIN_FAILED | 账号或密码错误 |
| 1003 | ACCOUNT_DISABLED | 账号已禁用 |
| 1004 | PHONE_EXISTS | 手机号已存在 |
| 1005 | PASSWORD_ERROR | 原密码错误 |
| 1006 | ACCOUNT_EMPTY | 账号不能为空 |
| 1007 | ROLE_INVALID | 角色值非法 |
| 1008 | STATUS_INVALID | 状态值非法 |
| 1009 | COOPERATION_STATUS_INVALID | 合作状态值非法 |
| 1010 | ONLY_OPERATE_SELF_ACCOUNT | 只能操作自己的账号 |
| 1011 | ONLY_MODIFY_SELF_PASSWORD | 只能修改自己的密码 |
| 1012 | DUPLICATE_ACCOUNT_OR_PHONE | 账号或手机号已存在 |
| 1013 | ACCOUNT_NOT_FOUND | 账号不存在 |
| 2001 | BUYER_NOT_FOUND | 买家不存在 |
| 2002 | BUYER_DISABLED | 买家已禁用 |
| 3001 | SELLER_NOT_FOUND | 卖家不存在 |
| 3002 | SELLER_DISABLED | 卖家已禁用 |
| 5001 | TODO_NOT_IMPLEMENTED | 第一周作业未实现 |
| 6001 | TOKEN_ABILITY_NOT_FOUND | Token 能力实现不存在 |
| 6002 | PASSWORD_ABILITY_NOT_FOUND | 密码能力实现不存在 |

## 10. 测试

- 单元：PasswordAbility、TokenAbility、AccountDomainService。
- 集成：验证建号与自主注册的账号、档案落库，验证建号档案写入失败时回滚，并使用账号 ID 与角色档案 ID 不同的数据核对登录响应和 JWT。覆盖登录失败、Token 拦截与分页。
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

本节记录课程下发时提供的样例、要求补齐的范围和演示验收路径。

- 已给：账号 + 买家的全部接口定义；登录、短信验证码（`infrastructure-port` 外部调用降级示例）、注册买家、修改/启停买家（`Consumer` 局部更新）、账号与买家详情查询（`GET /api/accounts/{accountId}`、`GET /api/buyers/{buyerId}`）的实现示例；`SellerDomainService`、`SellerController`、`SellerFacadeImpl`；JWT、BCrypt、token 拦截器。
- 原作业补齐项：
  - 账号：改密、分页、启停的完整实现（部分已给骨架）。
  - 买家：分页的完整实现。
  - 卖家：`SellerRepositoryImpl`、`SellerDomainFacadeImpl`、`SellerCmdFacadeImpl`、`SellerQueryFacadeImpl` 完整实现。
  - 对应分层单测与集成测试。
- 验收：Swagger/curl 可完成登录 → 查账号详情 → 注册买家 → 查买家详情 → 注册卖家 → 查卖家详情。
