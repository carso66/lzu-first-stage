# 【技术方案】第一阶段训练 用户服务 V1.0

## 文档变更日志

| 日期 | 版本 | 改动人 | 内容 |
|---|---|---|---|
| 2026-11-28 | 1.0.0 | 训练项目组 | 初始化 |
| 2026-12-08 | 1.1.0 | 李松岩 | 对照接口设计补全时序图，对照 UserServiceErrorCode 补全错误码 |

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

### 6.4 创建账号

    Client（Bearer token）→ TokenInterceptor
      → TokenAbility.parse → UserContextHolder
      → AccountController.create → AccountFacade.create
        → AccountCmdFacade.create
          → AccountDomainFacade.getByAccount（判重，已存在抛 ACCOUNT_EXISTS）
          → PasswordAbility.encode(BCrypt)
          → AccountDomainFacade.create → AccountRepository.save
        ← AccountResponse（手机号脱敏）

### 6.5 发送短信验证码

    Client → AccountController.sendSmsCode → AccountFacade.sendSmsCode
      → AccountCmdFacade.sendSmsCode
        → SmsAbility.sendCode → SmsProxy（infrastructure-port 外部 HTTP 调用/降级）
      ← SmsCodeResponse

### 6.6 账号分页

    Client（Bearer token）→ TokenInterceptor
      → TokenAbility.parse → UserContextHolder
      → AccountController.page → AccountFacade.page
        → AccountQueryFacade.page
          → AccountDomainFacade.page → AccountRepository.page
          → AccountConverter.toResponse（手机号脱敏）
        ← PageResult<AccountResponse>

### 6.7 启停账号

    Client（Bearer token）→ TokenInterceptor
      → TokenAbility.parse → UserContextHolder
      → AccountController.updateStatus → AccountFacade.updateStatus
        → AccountCmdFacade.updateStatus
          → UserStatusEnum.from（非法抛 STATUS_INVALID）
          → 校验是否操作本人账号（非本人抛 ONLY_OPERATE_SELF_ACCOUNT）
          → AccountDomainFacade.updateStatus → AccountRepository.updateStatus
        ← Void

### 6.8 修改密码

    Client（Bearer token）→ TokenInterceptor
      → TokenAbility.parse → UserContextHolder
      → AccountController.changePassword → AccountFacade.changePassword
        → AccountCmdFacade.changePassword
          → 校验是否修改本人密码（非本人抛 ONLY_MODIFY_SELF_PASSWORD）
          → AccountDomainFacade.getById（不存在抛 ACCOUNT_NOT_FOUND）
          → PasswordAbility.matches(oldPassword, hash)（错误抛 PASSWORD_ERROR）
          → PasswordAbility.encode(newPassword)
          → AccountDomainFacade.changePassword → AccountRepository.update（Consumer 局部更新密码）
        ← Void

### 6.9 买家分页

    Client（Bearer token）→ TokenInterceptor
      → TokenAbility.parse → UserContextHolder
      → BuyerController.page → BuyerFacade.page
        → BuyerQueryFacade.page
          → BuyerDomainFacade.page
            → BuyerRepository.page
            → AccountRepository.findByIds → enrichList 批量回填 AccountInfo
          → BuyerConverter.toResponse（手机号脱敏）
        ← PageResult<BuyerResponse>

### 6.10 修改买家

    Client（Bearer token）→ TokenInterceptor
      → TokenAbility.parse → UserContextHolder
      → BuyerController.update → BuyerFacade.update
        → BuyerCmdFacade.update
          → BuyerDomainFacade.update(buyerId, consumer)
            → BuyerRepository.update（BuyerDomainService.updateProfile 局部更新变更字段）
          → BuyerDomainFacade.getById
        ← BuyerResponse（手机号脱敏）

### 6.11 启停买家

    Client（Bearer token）→ TokenInterceptor
      → TokenAbility.parse → UserContextHolder
      → BuyerController.updateStatus → BuyerFacade.updateStatus
        → BuyerCmdFacade.updateStatus
          → UserStatusEnum.from（非法抛 STATUS_INVALID）
          → BuyerDomainFacade.updateStatus → BuyerDomainFacade.getById → BuyerRepository.updateStatus
        ← Void

### 6.12 注册卖家

    Client → SellerController.register → SellerFacade.register
      → SellerCmdFacade.register（@Transactional）
        → AccountDomainFacade.getByAccount（判重，已存在抛 ACCOUNT_EXISTS）
        → PasswordAbility.encode(BCrypt)
        → AccountDomainFacade.create（role=SELLER）→ AccountRepository.save
        → SellerDomainService.create(savedAccount, name, phone, shopName)
        → SellerDomainFacade.create → SellerRepository.save
      ← SellerResponse（手机号脱敏）

### 6.13 卖家详情

    Client（Bearer token）→ TokenInterceptor
      → TokenAbility.parse → UserContextHolder
      → SellerController.detail → SellerFacade.detail
        → SellerQueryFacade.detail
          → SellerDomainFacade.getById
            → SellerRepository.findById（不存在抛 SELLER_NOT_FOUND）
            → AccountRepository.findById → enrich 回填 AccountInfo
          → SellerConverter.toResponse（手机号脱敏）
        ← SellerResponse

### 6.14 卖家分页

    Client（Bearer token）→ TokenInterceptor
      → TokenAbility.parse → UserContextHolder
      → SellerController.page → SellerFacade.page
        → SellerQueryFacade.page
          → SellerDomainFacade.page
            → SellerRepository.page
            → AccountRepository.findByIds → enrichList 批量回填 AccountInfo
          → SellerConverter.toResponse（手机号脱敏）
        ← PageResult<SellerResponse>

### 6.15 修改卖家

    Client（Bearer token）→ TokenInterceptor
      → TokenAbility.parse → UserContextHolder
      → SellerController.update → SellerFacade.update
        → SellerCmdFacade.update
          → SellerDomainFacade.update(sellerId, consumer)
            → SellerRepository.update（SellerDomainService.updateProfile 局部更新变更字段）
          → SellerDomainFacade.getById
        ← SellerResponse（手机号脱敏）

### 6.16 启停卖家

    Client（Bearer token）→ TokenInterceptor
      → TokenAbility.parse → UserContextHolder
      → SellerController.updateStatus → SellerFacade.updateStatus
        → SellerCmdFacade.updateStatus
          → UserStatusEnum.from（非法抛 STATUS_INVALID）
          → SellerDomainFacade.updateStatus → SellerDomainFacade.getById → SellerRepository.updateStatus
        ← Void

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
