# 【技术方案】第一阶段训练 用户服务 V1.1（W1 学习实践）

> 对应需求：[PRD V1.1](PRD.md)；作业入口：[README](../README.md)。
> 本文按第一周基础作业要求补全。沿用现有项目结构和买家样板，以逐行文字说明调用流程；实现与测试记录见第 8.7、10 节。

## 文档变更日志

| 日期 | 版本 | 改动人 | 内容 |
|---|---|---|---|
| 2026-11-28 | 1.0.0 | 训练项目组 | 初始化 |
| 2026-12-10 | 1.1.0 | 郭子杰 | 补全第一周文字调用流程和待实现项；对照现有枚举整理错误码，列出基础测试与验收 |
| 2026-12-13 | 1.1.1 | 郭子杰 | 完成 W1 实现；补店铺名搜索、账号不存在的 404 映射、分层测试及 HTTP/事务回滚验收 |
| 2026-12-14 | 1.1.2 | 郭子杰 | 买卖家修改姓名、手机号时同事务同步账号资料；验证部分更新及手机号冲突回滚 |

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
| 已登录调用方 | 创建账号、查询账号/买家/卖家；本周不实现完整运营 RBAC |
| 账号本人 | 修改本人密码、启停本人账号；不得操作其他账号 |

账号改密、启停沿用 AccountFacadeImpl 已有的本人校验。

## 4. 领域模型

### 4.1 聚合划分

| 聚合根 | 内部对象 | 职责 |
|---|---|---|
| Account | `AccountInfo`；其中包含 `Password`、`Phone` 值对象 | 登录信息、角色、账号状态、改密 |
| Buyer | `BuyerInfo` + 复用的 `AccountInfo` | 买家资料、合作状态；通过 accountId 关联账号 |
| Seller | `SellerInfo` + 复用的 `AccountInfo` | 卖家资料、店铺名；通过 accountId 关联账号 |

沿用现有三张表和领域对象。Buyer/Seller 保留档案资料，并通过 accountId 关联账号；查询时由 DomainFacade 回填 AccountInfo。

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

索引：`uk_account(account)`、`uk_account_phone(phone)`（名称以 server 的 `schema.sql` 为准）。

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

索引：`uk_buyer_account(account_id)`。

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

索引：`uk_seller_account(account_id)`。

关联有效性由应用编排和注册事务保证；version 为预留字段。沿用现有索引，status 不额外建单列索引。

## 6. 时序

### 6.0 阅读约定与注册业务流程。

统一约定：

- 受保护接口先经 TokenInterceptor 验证 Token，缺失、无效或过期返回 401；Controller 校验请求参数，非法参数返回 400。
- Facade 是统一入口，Cmd 编排写操作，Query 编排读操作，DomainFacade 衔接 Repository。
- 正常结果统一封装 ApiResponse，手机号脱敏，不返回密码或哈希；异常响应及业务错误码见 §9。
- 账号改密、启停使用 accountId 判断是否为本人。登录响应和 Token 中的 userId 对卖家取 sellerId，对买家沿用 accountId。
- 请求结束清理登录上下文。以下流程沿用现有分层，错误码使用现有枚举。

买家/卖家注册的共同业务流程：

    提交注册资料 → 校验必填项
      → 校验账号是否已存在
      → 同一事务创建账号和对应档案
      ← 提交成功：返回账号、档案编号和脱敏资料
      ← 校验失败：400；重复账号或手机号：409
      ← 写入失败：整体回滚，无本次新增残留；其他未预期错误：500

### 6.1 登录

    Client → AccountFacade.login
      → AccountCmdFacade.login
        → AccountDomainFacade.getByAccount 查询规范化后的账号
        → AccountDomainService.checkLogin 校验账号状态和密码
        → 卖家通过 SellerDomainFacade.getByAccountId 查询卖家档案，取其主键作为 userId
        → TokenAbility.issue 签发 Token
      ← LoginResponse（token、accountId、userId、role、name）

账号不存在或密码错误返回 401，账号禁用返回 403。卖家账号缺少对应档案时返回 404（3001），不签发 Token。

### 6.2 创建账号

    Client（Bearer Token）→ AccountFacade.create
      → AccountCmdFacade.create
        → AccountDomainFacade.getByAccount 检查账号是否占用
        → 校验角色、BCrypt 加密、设置默认启用状态
        → AccountDomainFacade.create
          → AccountRepository.save
      ← AccountResponse（账号资料脱敏）

此接口创建独立账号；买家/卖家注册接口负责同时创建档案。非法角色返回 400，账号或手机号冲突返回 409。

### 6.3 短信验证码

    Client → AccountFacade.sendSmsCode
      → AccountCmdFacade.sendSmsCode
        → SmsAbility.sendCode
          → SmsProxy.send 调用外部短信示例
            → 成功：使用外部结果；异常：返回 Mock 降级结果
      ← SmsCodeResponse

免鉴权，复用 infrastructure-port 中已有调用与降级示例，本周不接入真实短信渠道。

### 6.4 账号详情

    Client（Bearer Token）→ AccountFacade.detail
      → AccountQueryFacade.detail
        → AccountDomainFacade.getById
          → AccountRepository.findById 按accountId读取
        → AccountConverter.toResponse
      ← AccountResponse（资料脱敏）

目标记录不存在返回 404。

### 6.5 账号分页

    Client（Bearer Token）→ AccountFacade.page
      → AccountQueryFacade.page
        → AccountDomainFacade.page
          → AccountRepository.page 按关键字与状态分页
        → AccountConverter.toResponse 转换当前页记录
      ← PageResult（list、total、page、size）

关键字匹配账号或名称，与状态条件组合筛选；默认第 1 页、每页 10 条，按 id 倒序。空页返回空列表并保留分页元信息。

### 6.6 账号启停

    Client（Bearer Token）→ AccountFacade.updateStatus
      → 校验路径 accountId 与当前登录账号一致
      → AccountCmdFacade.updateStatus
        → UserStatusEnum.from 校验状态
        → AccountDomainFacade.updateStatus
          → 查询账号，确认存在
          → AccountRepository.updateStatus 局部更新状态
      ← 操作成功

非本人使用 ONLY_OPERATE_SELF_ACCOUNT 拒绝；非法状态返回 400，账号不存在按 PRD 返回 404。禁用后再次登录返回 403。

### 6.7 账号改密

    Client（Bearer Token）→ AccountFacade.changePassword
      → 校验路径 accountId 与当前登录账号一致
      → AccountCmdFacade.changePassword
        → AccountDomainFacade.changePassword（复用已有密码能力）
          → AccountRepository.findById 查询账号
          → AccountDomainService.verifyPassword 校验原密码
          → AccountDomainService.changePassword 生成 BCrypt 哈希
          → AccountRepository.updatePassword 局部保存新密码
      ← 操作成功

非本人使用 ONLY_MODIFY_SELF_PASSWORD 拒绝；账号不存在按 PRD 返回 404，原密码错误使用 PASSWORD_ERROR 且不更新。改密后旧密码登录失败、新密码登录成功。

### 6.8 买家注册

    Client → BuyerFacade.register
      → BuyerCmdFacade.register（@Transactional）
        → AccountDomainFacade.getByAccount 检查账号
        → BCrypt 加密，构建默认启用的 BUYER 账号
        → AccountDomainFacade.create → AccountRepository.save
        → BuyerDomainService.create 构建关联账号的档案
        → BuyerDomainFacade.create → BuyerRepository.save
        → BuyerConverter.toResponse
      ← 事务提交成功后返回 BuyerResponse（账号/档案编号、脱敏资料）

账号与档案同一事务：账号或手机号冲突返回 409；任一步写入失败均回滚本次写入，其他未预期错误返回 500。异常向外传播，不能吞掉异常后返回成功。

### 6.9 买家详情

    Client（Bearer Token）→ BuyerFacade.detail
      → BuyerQueryFacade.detail
        → BuyerDomainFacade.getById
          → BuyerRepository.findById 按buyerId读取
          → AccountRepository.findById 回填 AccountInfo
        → BuyerConverter.toResponse
      ← BuyerResponse（资料脱敏）

目标记录不存在返回 404。

### 6.10 买家分页

    Client（Bearer Token）→ BuyerFacade.page
      → BuyerQueryFacade.page
        → BuyerDomainFacade.page
          → BuyerRepository.page 按关键字与状态分页
          → AccountRepository.findByIds 批量回填 AccountInfo
        → BuyerConverter.toResponse 转换当前页记录
      ← PageResult（list、total、page、size）

关键字匹配姓名或手机号，与状态条件组合筛选；默认第 1 页、每页 10 条，按 id 倒序。空页返回空列表并保留分页元信息。

### 6.11 修改买家资料

    Client（Bearer Token）→ BuyerFacade.update
      → BuyerCmdFacade.update
        → BuyerDomainFacade.getById，取得关联 accountId
        → BuyerDomainFacade.update
          → BuyerRepository.update(id, consumer)
            → 读取档案，应用 BuyerDomainService.updateProfile 规则
            → 仅保存变化字段
        → AccountDomainFacade.updateProfile(accountId, name, phone)
          → AccountRepository.update + AccountDomainService.updateProfile
          → 仅同步传入的非空白姓名、手机号
        → BuyerDomainFacade.getById 重新查询
        → BuyerConverter.toResponse
      ← BuyerResponse（最新脱敏资料）

可修改姓名、手机号、合作状态；非法合作状态返回 400。目标不存在返回 404，规则校验失败不写入；省略字段保留原值，无变化不执行更新。

BuyerCmdFacade.update 使用 @Transactional，将买家修改和账号资料同步放在同一事务中。账号手机号唯一索引冲突时返回 409，买家与账号的本次修改一起回滚；合作状态仅保存在买家档案。

### 6.12 买家启停

    Client（Bearer Token）→ BuyerFacade.updateStatus
      → BuyerCmdFacade.updateStatus
        → UserStatusEnum.from 校验状态
        → BuyerDomainFacade.updateStatus
          → 查询档案，确认存在
          → BuyerRepository.updateStatus 局部更新状态
      ← 操作成功

非法状态返回 400，档案不存在返回 404。仅修改买家档案状态，不自动修改账号状态；禁用档案不能用于对应下游业务。

### 6.13 卖家注册

    Client → SellerFacade.register
      → SellerCmdFacade.register（@Transactional）
        → AccountDomainFacade.getByAccount 检查账号
        → BCrypt 加密，构建默认启用的 SELLER 账号
        → AccountDomainFacade.create → AccountRepository.save
        → SellerDomainService.create 构建关联账号的档案
        → SellerDomainFacade.create → SellerRepository.save
        → SellerConverter.toResponse
      ← 事务提交成功后返回 SellerResponse（账号/档案编号、脱敏资料）

账号与档案同一事务：账号或手机号冲突返回 409；任一步写入失败均回滚本次写入，其他未预期错误返回 500。异常向外传播，不能吞掉异常后返回成功。

### 6.14 卖家详情

    Client（Bearer Token）→ SellerFacade.detail
      → SellerQueryFacade.detail
        → SellerDomainFacade.getById
          → SellerRepository.findById 按sellerId读取
          → AccountRepository.findById 回填 AccountInfo
        → SellerConverter.toResponse
      ← SellerResponse（资料脱敏）

目标记录不存在返回 404。

### 6.15 卖家分页

    Client（Bearer Token）→ SellerFacade.page
      → SellerQueryFacade.page
        → SellerDomainFacade.page
          → SellerRepository.page 按关键字与状态分页
          → AccountRepository.findByIds 批量回填 AccountInfo
        → SellerConverter.toResponse 转换当前页记录
      ← PageResult（list、total、page、size）

关键字匹配姓名、手机号或店铺名，与状态条件组合筛选；默认第 1 页、每页 10 条，按 id 倒序。空页返回空列表并保留分页元信息。

### 6.16 修改卖家资料

    Client（Bearer Token）→ SellerFacade.update
      → SellerCmdFacade.update
        → SellerDomainFacade.getById，取得关联 accountId
        → SellerDomainFacade.update
          → SellerRepository.update(id, consumer)
            → 读取档案，应用 SellerDomainService.updateProfile 规则
            → 仅保存变化字段
        → AccountDomainFacade.updateProfile(accountId, name, phone)
          → AccountRepository.update + AccountDomainService.updateProfile
          → 仅同步传入的非空白姓名、手机号
        → SellerDomainFacade.getById 重新查询
        → SellerConverter.toResponse
      ← SellerResponse（最新脱敏资料）

可修改姓名、手机号、店铺名称。目标不存在返回 404，规则校验失败不写入；省略字段保留原值，无变化不执行更新。

SellerCmdFacade.update 使用 @Transactional，同步账号姓名、手机号；店铺名称只保存在卖家档案。账号手机号冲突时返回 409，账号与卖家的本次修改一起回滚。

### 6.17 卖家启停

    Client（Bearer Token）→ SellerFacade.updateStatus
      → SellerCmdFacade.updateStatus
        → UserStatusEnum.from 校验状态
        → SellerDomainFacade.updateStatus
          → 查询档案，确认存在
          → SellerRepository.updateStatus 局部更新状态
      ← 操作成功

非法状态返回 400，档案不存在返回 404。仅修改卖家档案状态，不自动修改账号状态；禁用档案不能用于对应下游业务。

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

- JWT 的 subject 保存 accountId，其他字段包括 userId、role、name、exp。卖家需重新登录以获取含正确 sellerId 的新 Token。
- 本地密钥在 bootstrap-local.yml 中配置。dev 从 Nacos 或部署环境传入，至少 32 字节。
- TokenAbility 接口在 domain/ability/token；JwtTokenAbilityImpl 实现在 infrastructure-port/ability/token。
- TokenInterceptor 拦截 `/api/**` 并校验 Authorization: Bearer；白名单：登录（`/api/accounts/login`）、短信验证码（`/api/accounts/sms-code`）、买家注册（`/api/buyers/register`）、卖家注册（`/api/sellers/register`）；健康检查、Swagger、H2 console 不在 `/api/**` 下默认放行。
- UserContext 是 account 值对象；UserContextHolder 使用 ThreadLocal，afterCompletion 清理。

### 8.3 事务

- 注册买家/卖家：Account 与 Buyer/Seller 同一事务；用 @Transactional。
- 修改买家/卖家资料：档案与账号姓名、手机号同一事务更新；异常传播出事务边界，两表修改一起回滚。
- 账号已存在先查一次，DB 唯一索引兜底。
- 不做分布式事务；本服务只有一个库。
- 注册失败时异常须传播出事务边界；通过真实数据库集成测试验证两表回滚。

### 8.4 唯一性

- account.account 唯一索引；account.phone 唯一索引。
- buyer.account_id / seller.account_id 唯一索引。
- 捕获 DuplicateKeyException 转 409。

### 8.5 Nacos

- local 默认关闭注册，联调时用 `LOCAL_NACOS_DISCOVERY_ENABLED=true` 接入本机 Nacos。
- dev 注册到内部 Nacos。启动时先加载 resources 中的教学配置，再读取 Nacos 同名 Data ID 进行覆盖。
- 无网关；接口直连 8081。

### 8.6 实现方式

- 参考已有 Account/Buyer 实现补齐 Seller，沿用现有 Controller、Facade、领域对象和数据库表。
- Converter 使用静态 INSTANCE；资料更新使用已有 Consumer 局部更新方式。
- CmdFacade 分别调用档案 DomainFacade 与 AccountDomainFacade，不在 DomainFacade 之间互相调用。账号同步复用 AccountRepository.update，不扩展 HTTP 接口。
- 详情查询回填 AccountInfo，分页批量回填账号信息；关键字与状态组合筛选。
- 本地使用默认 local 配置和 H2，先完成用户服务作业。

### 8.7 已完成实现清单（7 个实现类、21 个方法）

| 实现类 | 已完成方法 | 基本实现方式 |
|---|---|---|
| AccountCmdFacadeImpl | changePassword、updateStatus | 复用 AccountDomainFacade 的改密、启停能力，使用已有密码能力和状态枚举 |
| AccountQueryFacadeImpl | page | 查询账号分页，转换列表并保留分页信息 |
| BuyerQueryFacadeImpl | page | 复用买家分页和账号回填，转换为响应列表 |
| SellerRepositoryImpl | findById、findByAccountId、page、save、update、updateStatus | 参考 BuyerRepositoryImpl，完成查询、新增、局部修改及启停 |
| SellerDomainFacadeImpl | create、getById、getByAccountId、update、updateStatus、page | 参考 BuyerDomainFacadeImpl，调用仓储、处理不存在及回填账号信息 |
| SellerCmdFacadeImpl | register、update、updateStatus | 参考 BuyerCmdFacadeImpl；注册同事务创建 SELLER 账号和档案，复用领域规则修改资料 |
| SellerQueryFacadeImpl | detail、page | 查询卖家详情或分页，通过 SellerConverter 转换响应 |

getByAccountId/findByAccountId 是内部方法，不增加 HTTP 接口。对应分层测试与自动化验收见第 10 节。

## 9. 错误码

直接使用现有 UserServiceErrorCode，业务异常通过 BizException 抛出。下表与枚举定义对应，保留原有编号和含义。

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
| 6001 | TOKEN_ABILITY_NOT_FOUND | Token 能力实现不存在 |
| 6002 | PASSWORD_ABILITY_NOT_FOUND | 密码能力实现不存在 |
| 5001 | TODO_NOT_IMPLEMENTED | 第一周作业未实现 |

响应体 code 表示具体业务原因，HTTP 状态由 GlobalExceptionHandler 统一处理。例如账号已存在返回 HTTP 409、业务 code=1001。

## 10. 测试与验收

### 10.1 分层单元测试

参考项目已有测试样板，使用 JUnit 5、Mockito。测试断言返回字段、具体错误码或更新结果。

| 测试对象 | 基础覆盖内容 |
|---|---|
| AccountCmdFacadeImpl | 改密成功、原密码错误；启停成功、非法状态；保留本人操作校验 |
| AccountQueryFacadeImpl、BuyerQueryFacadeImpl | 分页转换、分页信息、空列表 |
| SellerRepositoryImpl | 按id/账号查询、分页、新增、局部更新、启停；无变化不更新 |
| SellerDomainFacadeImpl | 创建、查询、不存在、资料修改、启停、账号信息回填和分页批量回填 |
| SellerCmdFacadeImpl | 注册角色和调用流程、账号冲突；资料修改和状态校验 |
| SellerQueryFacadeImpl | 详情、分页及响应转换 |
| SellerConverter、SellerPOConverter | 字段转换、枚举、手机号脱敏和null输入 |
| SellerDomainService | 默认启用、资料修改、禁用校验 |

已有登录、Token、密码和买家测试继续保留。测试按 Arrange/Act/Assert 组织。

### 10.2 集成与接口验证

- 买家注册、登录、账号及买家详情查询继续可用。
- 卖家注册成功时同时生成 SELLER 账号与档案，关联正确，响应手机号脱敏。
- 卖家档案写入失败时，账号和档案两侧均无本次新增残留；通过 Spring 与 H2 的真实事务测试验证。
- 账号、买家、卖家分页按关键字和状态筛选；卖家资料修改、启停后查询结果正确。
- 本人改密后旧密码登录失败、新密码成功；禁用账号后再次登录失败。
- 重复账号/手机号返回409，无Token返回401，禁用账号登录返回403；错误原密码、非法状态、不存在记录按方案返回错误。

第一阶段整体覆盖率目标沿用原文：行70%/分支50%，收口80%/60%。

### 10.3 验收方式

在仓库根目录执行：

```powershell
mvn -f user-service/pom.xml clean test
```

启动服务后通过 Swagger/curl 演示：

    登录 → 查账号详情 → 注册买家 → 查买家详情 → 注册卖家 → 查卖家详情
      → 验证账号/买家/卖家分页
      → 验证账号改密、启停及卖家修改、启停
      → 验证重复注册、无Token、禁用登录等失败场景

内存库没有账号时，先注册一个买家用于登录准备。使用实际返回的accountId/buyerId/sellerId，并为不同注册准备不同账号和手机号。

测试结果和实际验证范围见下节。接口验收使用随机端口上的真实 HTTP 请求，无需先手动启动 8081 服务。

### 10.4 实现说明与验证范围（2026-12-13）

执行命令：在仓库根目录运行 `mvn -o -B -ntp -f user-service/pom.xml test`（本机使用 Maven 安装目录中的 mvn.cmd）。

结果：BUILD SUCCESS；27 个测试类、100 个测试用例，失败 0、错误 0、跳过 0。

| 模块 | 用例数 | 结果 |
|---|---:|---|
| common | 4 | 通过 |
| domain | 9 | 通过 |
| application | 53 | 通过 |
| infrastructure | 22 | 通过 |
| infrastructure-port | 2 | 通过 |
| server | 10 | 通过 |

- 卖家分页条件为 (姓名 LIKE 关键字 OR 手机号 LIKE 关键字 OR 店铺名 LIKE 关键字) AND 状态；保留 id 倒序和分页信息。
- ACCOUNT_NOT_FOUND 使用现有业务码 1013，HTTP 状态补齐为 404；本人操作限制继续使用原有业务码及 HTTP 400，不扩展权限体系。
- AccountCmdFacadeImplTest、AccountDomainFacadeImplTest 验证改密能力调用、旧密码错误不写库、状态转换和不存在记录。
- AccountQueryFacadeImplTest、BuyerQueryFacadeImplTest、SellerQueryFacadeImplTest 验证详情/分页转换、手机号脱敏、空页及分页元信息。
- SellerRepositoryImplTest 验证查询、新增回填、局部修改、无变化不更新、启停和不存在记录。
- SellerDomainFacadeImplTest 验证创建、两种查询、资料修改、启停、单条及批量账号信息回填。
- SellerCmdFacadeImplTest、SellerConverterTest、SellerPOConverterTest、SellerDomainServiceTest 验证注册角色与密码 hash、账号冲突、资料修改、状态、字段转换和脱敏。
- Week1AcceptanceTest 通过 HTTP 验证登录、账号/买家/卖家详情、三个分页接口、卖家修改及启停、账号改密及启停、重复注册、无效 Token、非法状态和不存在记录。
- SellerRegistrationRollbackTest 在独立 H2 库中增加临时约束，制造卖家写入失败，确认账号和卖家均无新增残留；解除故障后相同账号可重新注册。测试期间预期出现一次 HTTP 500 和数据库约束异常日志。
- 保留教学项目的 Token 规则：禁用账号后禁止再次登录，已经签发的 Token 在到期前仍可用；卖家档案启停与账号启停分别处理。
- 验证方式为自动化 HTTP 请求；Swagger/curl 可按第 10.3 节另行演示。行/分支覆盖率本次未测量。

### 10.5 资料同步验证（2026-12-14）

- BuyerCmdFacade.update 与 SellerCmdFacade.update 取得关联 accountId，在同一事务内更新档案，再调用 AccountDomainFacade.updateProfile 同步本次传入的姓名、手机号。
- 账号更新复用 AccountRepository.update 的字段差异比较；null 或空白字段保留原值，未修改登录账号、密码、角色、启停状态、创建时间和版本。
- ProfileSynchronizationIntegrationTest 通过真实 HTTP 与独立 H2 库分别验证买家、卖家只改姓名、只改手机号、空白字段不覆盖、合作状态/店铺名独立保存。
- 使用另一角色已占用的手机号修改资料时，账号唯一索引触发冲突，返回 HTTP 409；验证档案与账号的全部字段、更新时间均回滚。
- 新增/扩展 AccountDomainServiceTest、AccountDomainFacadeImplTest、BuyerCmdFacadeImplTest、SellerCmdFacadeImplTest 与 AccountRepositoryImplTest，覆盖规则及分层调用。
- 执行 `mvn -o -B -ntp -f user-service/pom.xml test`：BUILD SUCCESS，30 个测试类、112 个用例，失败 0、错误 0、跳过 0。第 10.4 节保留 12 月 13 日的历史验证记录。
- 本次按请求字段同步，不批量修复历史不一致数据；旧资料需要重新提交待同步的姓名、手机号。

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

以下保留原始作业要求；本次实现状态见第 8.7 节，验证记录见第 10 节。

- 已给：账号 + 买家的全部接口定义；登录、短信验证码（`infrastructure-port` 外部调用降级示例）、注册买家、修改/启停买家（`Consumer` 局部更新）、账号与买家详情查询（`GET /api/accounts/{accountId}`、`GET /api/buyers/{buyerId}`）的实现示例；`SellerDomainService`、`SellerController`、`SellerFacadeImpl`；JWT、BCrypt、token 拦截器。
- 待补：
  - 账号：改密、分页、启停的完整实现（部分已给骨架）。
  - 买家：分页的完整实现。
  - 卖家：`SellerRepositoryImpl`、`SellerDomainFacadeImpl`、`SellerCmdFacadeImpl`、`SellerQueryFacadeImpl` 完整实现。
  - 对应分层单测与集成测试。
- 验收：Swagger/curl 可完成登录 → 查账号详情 → 注册买家 → 查买家详情 → 注册卖家 → 查卖家详情。
