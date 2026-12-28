# user-service Account（账号）关键字手册

> 范围：Account 调用链涉及的 71 个 `src/main/java` 源码文件（controller → facade → cmd/query → domain facade → domain → repository → mapper、能力实现、转换器、拦截器、公共常量/错误码等），不含测试与 server 启动类。
> 说明：Lombok 自动生成的 getter/setter/构造器/equals/hashCode/toString 不单独列出；`@Xxx` 是注解，不是 Java 语法关键字。
> 相关：[Account 逐层调用时序](account-call-sequence.md)、[Account 注解说明](account-annotations.md)。

## A. 业务术语与字段

### A1 核心术语

| 术语 | 含义 | 对应代码 |
|---|---|---|
| 账号聚合根 | 账号模块的数据入口，持有 `AccountInfo`；`Buyer`/`Seller` 也复用 `AccountInfo` | `domain/aggregate/account/root/Account` |
| 账号信息实体 | 承载登录账号、密码、名称、手机号、状态、角色 | `domain/aggregate/account/entity/AccountInfo` |
| 密码值对象 | 只保存 BCrypt hash，不保存明文 | `domain/aggregate/account/valueobject/Password` |
| 手机号值对象 | 包装号码字符串，避免在领域对象中传裸字符串 | `domain/aggregate/account/valueobject/Phone` |
| 登录用户上下文 | Token 解析后的当前用户信息，作为方法参数/ThreadLocal 内容 | `domain/aggregate/account/valueobject/UserContext` |
| 登录上下文持有器 | 用 `ThreadLocal` 存放当前请求的 `UserContext`，请求结束必须 `clear` | `application/config/UserContextHolder` |
| Token 拦截器 | 拦截 `/api/**`，解析 `Authorization: Bearer <token>`，写上下文；白名单放行 | `application/config/TokenInterceptor` |
| 领域规则 | 账号规范化、启用校验、密码校验、改密、登录统一校验（静态方法） | `domain/service/AccountDomainService` |
| 仓储端口 | 领域层定义的账号聚合读写接口，实现放 infrastructure | `domain/aggregate/account/repository/AccountRepository` |
| 仓储实现 | PO ↔ Domain 转换 + 调用 MyBatis-Plus Mapper | `infrastructure/db/repository/AccountRepositoryImpl` |
| PO | 数据库表 `account` 的持久化对象 | `infrastructure/db/entity/AccountPO` |
| Mapper | MyBatis-Plus `BaseMapper<AccountPO>` | `infrastructure/db/mapper/AccountMapper` |
| Ability（能力） | 对密码、Token、短信等技术/外部能力的领域抽象 | `PasswordAbility` / `TokenAbility` / `SmsAbility` |
| Provider | 注入所有 Ability 实现，按 `provider()` 标识选择默认实现（bcrypt / jwt） | `PasswordAbilityProvider` / `TokenAbilityProvider` |
| 业务异常 | 只能基于错误码枚举抛出的运行时异常 | `common/exception/BizException` |
| 错误码 | 业务错误码、消息的统一枚举 | `common/exception/UserServiceErrorCode` |
| 统一响应 | `ApiResponse<T>`：`code` / `message` / `data`，由 `ResponseUtil` 构造 | `common/domain/response/ApiResponse`、`ResponseUtil` |
| 分页结果 | `PageResult<T>`：`list` / `total` / `page` / `size` | `common/domain/dto/PageResult` |
| 脱敏 | 手机号保留前 3 后 4，中间 `****` | `common/util/MaskUtil` |
| BCrypt | 密码哈希实现，默认 `BCryptPasswordEncoder`（strength 10） | `BCryptPasswordAbilityImpl` |
| JWT | HS256 签发/解析；subject=accountId，claims 带 userId/role/name；默认 120 分钟 | `JwtTokenAbilityImpl` |
| 短信验证码降级 | 外部短信服务异常时返回 mock 验证码 `123456` | `SmsProxy`、`SmsConstants.MOCK_CODE` |
| TODO 作业点 | 分页、启停、改密在 Cmd/Query 层尚未实现，抛 `TODO_NOT_IMPLEMENTED` | `AccountQueryFacadeImpl.page`、`AccountCmdFacadeImpl.updateStatus/changePassword` |
| 跨服务契约 | `AccountFacade` 标注 `@FeignClient`，供其他服务调用；本服务内实际实现是 `AccountFacadeImpl` | `user-service-client/.../AccountFacade` |
| Converter | MapStruct 转换器，统一用静态 `INSTANCE`，不交给 Spring | `application/converter`、`infrastructure/db/converter` |

### A2 字段字典

#### A2.1 领域 ↔ PO/数据库 ↔ 对外契约

| 概念 | 领域层 | PO / 表字段（类型） | Client 契约 | VO | 说明 |
|---|---|---|---|---|---|
| 主键 | `BaseEntity.id`（Long）；`AccountInfo.accountId`（Long） | `id` / `id BIGINT AUTO_INCREMENT PRIMARY KEY` | `accountId` | `accountId` | `AccountInfo.accountId` 与 `Account.id` 同步回填；JWT subject 用 `id` |
| 登录账号 | `AccountInfo.account`（String） | `account` / `account VARCHAR(64) NOT NULL` | `account` | `account` | 唯一索引 `uk_account`；查询前 `normalizeAccount` 会 trim |
| 密码 | `AccountInfo.password`（Password） | `passwordHash` / `password_hash VARCHAR(100) NOT NULL` | 入参 `password` / `oldPassword` / `newPassword`，出参不返回 | 同左 | 只存 hash；`Password.hash`；`Password.matches(raw, ability)` |
| 名称 | `AccountInfo.name`（String） | `name` / `name VARCHAR(64)` | `name` | `name` | — |
| 手机号 | `AccountInfo.phone`（Phone） | `phone` / `phone VARCHAR(32)` | `phone` | `phone` | 唯一索引 `uk_account_phone`；出参脱敏 `138****0001`；短信入参用原手机号 |
| 状态 | `AccountInfo.status`（UserStatusEnum） | `status` / `status TINYINT NOT NULL DEFAULT 1` | `status`（Integer） | `status`（Integer） | `ENABLED=1`，`DISABLED=0` |
| 角色 | `AccountInfo.role`（UserTypeEnum） | `role` / `role VARCHAR(16) NOT NULL` | `role`（String） | `role`（String） | `BUYER` / `SELLER` |
| 创建时间 | `BaseEntity.createdAt`（Long） | `createdAt` / `created_at BIGINT` | 不返回 | 不返回 | 毫秒时间戳 |
| 更新时间 | `BaseEntity.updatedAt`（Long） | `updatedAt` / `updated_at BIGINT` | 不返回 | 不返回 | 毫秒时间戳 |
| 版本号 | `BaseEntity.version`（Integer） | `version` / `version INT DEFAULT 0` | 不返回 | 不返回 | 初始值 `INITIAL_VERSION=0`；当前未配置 MyBatis-Plus 乐观锁拦截器 |
| 验证码 | `SmsCodeResponse.code` | 不落库 | `code` | `code` | mock 降级返回 `123456` |
| JWT | `UserContext` | 不落库 | `LoginResponse.token` | `LoginResponseVO.token` | `Authorization: Bearer <token>` |
| 用户 id | `UserContext.userId` | 不落库 | `LoginResponse.userId` | `LoginResponseVO.userId` | 本示例等于 `accountId` |

#### A2.2 请求对象字段与校验

| 对象 | 字段 | 校验/说明 |
|---|---|---|
| `CreateAccountRequestVO` / `CreateAccountRequest` | `account` | `@NotBlank` 登录账号（全局唯一） |
| | `password` | `@NotBlank` 明文密码，服务端 BCrypt 后入库 |
| | `name` | `@NotBlank` 名称 |
| | `phone` | 无校验注解；全局唯一由数据库/业务保证 |
| | `role` | `@NotBlank`，`BUYER` / `SELLER` |
| `LoginRequestVO` / `LoginRequest` | `account` | `@NotBlank` |
| | `password` | `@NotBlank` 明文密码，只在传输层出现 |
| `ChangePasswordRequestVO` / `ChangePasswordRequest` | `oldPassword` | `@NotBlank` 原密码 |
| | `newPassword` | `@NotBlank` 新密码 |
| `UpdateStatusRequestVO` / `UpdateStatusRequest` | `status` | `@NotNull`，1 启用 / 0 禁用 |
| `SmsCodeRequestVO` / `SmsCodeRequest` | `phone` | `@NotBlank` 接收验证码的手机号 |

#### A2.3 响应对象字段

| 对象 | 字段 |
|---|---|
| `AccountResponseVO` / `AccountResponse` / `AccountDTO` | `accountId`、`account`、`name`、`phone`（已脱敏）、`status`、`role` |
| `LoginResponseVO` / `LoginResponse` | `token`、`accountId`、`userId`、`role`、`name` |
| `SmsCodeResponseVO` / `SmsCodeResponse` | `code` |
| `ApiResponse<T>` | `code`、`message`、`data` |
| `PageResult<T>` | `list`、`total`、`page`、`size` |

### A3 枚举、常量、路径与错误码

#### A3.1 状态与角色

| 枚举 | 枚举值 | 字段/方法 |
|---|---|---|
| `UserStatusEnum` | `ENABLED(1)`、`DISABLED(0)` | `code`；`getCode()`；`from(Integer)`（空返回 null，未知抛 `STATUS_INVALID`） |
| `UserTypeEnum` | `BUYER`、`SELLER` | `from(String)`（空/非法抛 `ROLE_INVALID`；会 trim 并转大写后 `valueOf`） |

#### A3.2 业务错误码（`UserServiceErrorCode`）

| 枚举 | code | 消息 | 备注 |
|---|---|---|---|
| `SUCCESS` | 0 | 成功 | 统一响应成功码 |
| `PARAM_ERROR` | 400 | 参数错误 | 默认 HTTP 400 |
| `UNAUTHORIZED` | 401 | 未登录或登录已过期 | HTTP 401 |
| `FORBIDDEN` | 403 | 无权限 | HTTP 403 |
| `NOT_FOUND` | 404 | 资源不存在 | HTTP 404 |
| `CONFLICT` | 409 | 资源冲突 | HTTP 409 |
| `INTERNAL_ERROR` | 500 | 系统异常 | HTTP 500 |
| `ACCOUNT_EXISTS` | 1001 | 账号已存在 | HTTP 409 |
| `LOGIN_FAILED` | 1002 | 账号或密码错误 | HTTP 401 |
| `ACCOUNT_DISABLED` | 1003 | 账号已禁用 | HTTP 403 |
| `PHONE_EXISTS` | 1004 | 手机号已存在 | HTTP 409 |
| `PASSWORD_ERROR` | 1005 | 原密码错误 | HTTP 400 |
| `ACCOUNT_EMPTY` | 1006 | 账号不能为空 | HTTP 400 |
| `ROLE_INVALID` | 1007 | 角色值非法 | HTTP 400 |
| `STATUS_INVALID` | 1008 | 状态值非法 | HTTP 400 |
| `COOPERATION_STATUS_INVALID` | 1009 | 合作状态值非法 | 买家相关，HTTP 400 |
| `ONLY_OPERATE_SELF_ACCOUNT` | 1010 | 只能操作自己的账号 | HTTP 400 |
| `ONLY_MODIFY_SELF_PASSWORD` | 1011 | 只能修改自己的密码 | HTTP 400 |
| `DUPLICATE_ACCOUNT_OR_PHONE` | 1012 | 账号或手机号已存在 | HTTP 409 |
| `ACCOUNT_NOT_FOUND` | 1013 | 账号不存在 | **当前 `toStatus` 未单独映射，走默认 HTTP 400** |
| `BUYER_NOT_FOUND` | 2001 | 买家不存在 | HTTP 404 |
| `BUYER_DISABLED` | 2002 | 买家已禁用 | HTTP 403 |
| `SELLER_NOT_FOUND` | 3001 | 卖家不存在 | HTTP 404 |
| `SELLER_DISABLED` | 3002 | 卖家已禁用 | HTTP 403 |
| `TOKEN_ABILITY_NOT_FOUND` | 6001 | Token 能力实现不存在 | HTTP 400 |
| `PASSWORD_ABILITY_NOT_FOUND` | 6002 | 密码能力实现不存在 | HTTP 400 |
| `TODO_NOT_IMPLEMENTED` | 5001 | 第一周作业未实现 | HTTP 400 |

HTTP 状态映射见 `GlobalExceptionHandler.toStatus`；`DuplicateKeyException` 固定 409，参数校验失败 400，其他未捕获异常 500。

#### A3.3 常量与配置键

| 常量类 | 常量 | 值 |
|---|---|---|
| `UserApiConstants` | `API_PATH_PATTERN` | `/api/**` |
| | `ACCOUNT_BASE` | `/api/accounts` |
| | `PATH_CREATE` / `PATH_LOGIN` / `PATH_PAGE` | `/create` / `/login` / `/page` |
| | `PATH_ACCOUNT_DETAIL` / `PATH_ACCOUNT_STATUS` / `PATH_ACCOUNT_PASSWORD` / `PATH_ACCOUNT_SMS_CODE` | `/{accountId}` / `/{accountId}/status` / `/{accountId}/password` / `/sms-code` |
| | `VAR_ACCOUNT_ID` | `accountId` |
| | `ACCOUNT_CREATE` / `ACCOUNT_LOGIN` / `ACCOUNT_DETAIL` / `ACCOUNT_PAGE` / `ACCOUNT_STATUS` / `ACCOUNT_PASSWORD` / `ACCOUNT_SMS_CODE` | `/api/accounts/create` / `/login` / `/{accountId}` / `/page` / `/{accountId}/status` / `/{accountId}/password` / `/sms-code`（均以 `/api/accounts` 为前缀） |
| `AuthConstants` | `TOKEN_HEADER` | `Authorization` |
| | `BEARER_PREFIX` / `BEARER_PREFIX_LENGTH` | `Bearer ` / 7 |
| | `HTTP_METHOD_OPTIONS` | `OPTIONS` |
| | `CONTENT_TYPE_JSON_UTF8` | `application/json;charset=UTF-8` |
| | `CLAIM_USER_ID` / `CLAIM_ROLE` / `CLAIM_NAME` | `userId` / `role` / `name` |
| | `DEFAULT_EXPIRE_MINUTES` | `120` |
| | `OPENAPI_SECURITY_SCHEME_NAME` / `OPENAPI_BEARER_SCHEME` / `OPENAPI_BEARER_FORMAT` | `bearerAuth` / `bearer` / `JWT` |
| `PageConstants` | `DEFAULT_PAGE` / `DEFAULT_SIZE` | `1` / `10` |
| | `PARAM_PAGE` / `PARAM_SIZE` / `PARAM_KEYWORD` / `PARAM_STATUS` | `page` / `size` / `keyword` / `status` |
| | `DEFAULT_PAGE_TEXT` / `DEFAULT_SIZE_TEXT` | `"1"` / `"10"` |
| `SmsConstants` | `DEFAULT_URL` | `http://localhost:9999/mock/sms` |
| | `MOCK_CODE` | `"123456"` |
| `AbilityConstants` | `JWT` / `BCRYPT` | `jwt` / `bcrypt` |
| `BaseEntity` | `INITIAL_VERSION` | `0` |
| `MaskUtil` | `MIN_PHONE_LENGTH` / `PREFIX_LENGTH` / `SUFFIX_LENGTH` / `MASK` | `7` / `3` / `4` / `"****"` |
| 配置键 | `app.jwt.secret` / `app.jwt.expire-minutes` / `app.sms.url` | JWT 密钥 / 默认 120 分钟 / 默认 `SmsConstants.DEFAULT_URL` |

#### A3.4 接口路径与鉴权

| 方法 | 路径 | Controller 方法 | 鉴权 | 当前状态 |
|---|---|---|---|---|
| POST | `/api/accounts/create` | `create` | 需要 Bearer Token | 已实现 |
| POST | `/api/accounts/login` | `login` | 免鉴权（白名单） | 已实现 |
| POST | `/api/accounts/sms-code` | `sendSmsCode` | 免鉴权（白名单） | 已实现 |
| GET | `/api/accounts/{accountId}` | `detail` | 需要 Bearer Token | 已实现 |
| GET | `/api/accounts/page` | `page` | 需要 Bearer Token | Query 层 TODO |
| PUT | `/api/accounts/{accountId}/status` | `updateStatus` | 需要 Bearer Token + 仅本人 | Cmd 层 TODO |
| PUT | `/api/accounts/{accountId}/password` | `changePassword` | 需要 Bearer Token + 仅本人 | Cmd 层 TODO |

### A4 业务动作规则

- **创建**：校验登录账号不存在（否则 `ACCOUNT_EXISTS`）→ 组装 `Account`/`AccountInfo` → BCrypt 加密密码 → 手机号值对象 → 状态 `ENABLED` → 角色枚举解析 → 保存 → 返回脱敏 `AccountResponse`。
- **登录**：账号规范化（空则 `ACCOUNT_EMPTY`）→ 按账号查询 → 账号不存在/密码错误统一 `LOGIN_FAILED` → 禁用账号 `ACCOUNT_DISABLED` → BCrypt 校验 → 构造 `UserContext` → 签发 JWT → 返回 token 和账号信息。
- **详情**：仅需登录，按 id 查询，不存在抛 `ACCOUNT_NOT_FOUND`；未做本人/管理员权限校验（注释说明 RBAC 未实现）。
- **分页**：按 `keyword` 对 `account`/`name` 模糊匹配、`status` 精确过滤、`id` 倒序；当前 `AccountQueryFacadeImpl.page` 抛 TODO，仓储 `page` 已实现。
- **启停**：`AccountFacadeImpl` 先从 `UserContextHolder` 取登录人，未登录 `UNAUTHORIZED`，非本人 `ONLY_OPERATE_SELF_ACCOUNT`；然后转状态枚举并更新；当前 Cmd 层 TODO。
- **改密**：同上的“仅本人”校验（错误码 `ONLY_MODIFY_SELF_PASSWORD`）；原密码校验失败转 `PASSWORD_ERROR`；新密码 BCrypt 后只更新 `password_hash`；当前 Cmd 层 TODO。
- **短信验证码**：经 `SmsAbilityImpl` → `SmsProxy` 调外部 HTTP，失败降级 `123456`。
- **局部更新**：启停只写 `status`，改密只写 `password_hash`，均更新 `updated_at`，不整对象覆盖。

## B. Java 语法关键字

扫描方式：对 71 个 Account 相关 `main` 源码文件，剔除注释与字符串/字符字面量后分词，与 Java 50 个关键字做区分大小写匹配。括号内为出现次数。

### B1 出现的关键字（27 个）

| 关键字 | 次数 | 作用 | Account 代码中的例子 |
|---|---|---|---|
| `abstract` | 1 | 抽象类/抽象方法 | `BaseEntity`：`public abstract class BaseEntity` |
| `boolean` | 7 | 布尔类型 | `PasswordAbility.matches(...)`、`AccountRepository.existsByAccount(...)` 返回 boolean；`TokenInterceptor.preHandle` 返回 boolean |
| `catch` | 4 | 捕获异常 | `AccountDomainFacadeImpl.changePassword` 捕获 `BizException`；`SmsProxy.send` 捕获 `Exception`；`UserTypeEnum.from` 捕获 `IllegalArgumentException`；`TokenInterceptor.preHandle` 捕获 `Exception` |
| `class` | 63 | 类声明 | `Account`、`AccountInfo`、`AccountController`、`AccountPO` 等 |
| `default` | 8 | 接口默认方法（此处无 switch） | `AccountConverter.fillResponse/fillDTO`；`AccountPOConverter` 的 `toPassword`、`toPhone`、`toStatus`、`fromStatus`、`toRole`、`fromRole` |
| `enum` | 3 | 枚举声明 | `UserStatusEnum`、`UserTypeEnum`、`UserServiceErrorCode` |
| `extends` | 5 | 类继承/接口继承 | `Account extends BaseEntity`；`AccountMapper extends BaseMapper<AccountPO>`；`BizException extends RuntimeException`；`PasswordAbility extends AbilityProviderAware`；`TokenAbility extends AbilityProviderAware` |
| `final` | 68 | 不可继承/不可重新赋值/常量 | `public final class AccountDomainService`；`public static final String ACCOUNT_BASE`；`private final AccountRepository accountRepository` |
| `for` | 1 | 循环 | `UserStatusEnum.from` 中的 `for (UserStatusEnum status : values())` |
| `if` | 33 | 条件判断 | 判空、状态校验、参数校验等 |
| `implements` | 10 | 实现接口 | `AccountFacadeImpl implements AccountFacade`、`AccountRepositoryImpl implements AccountRepository`、`BCryptPasswordAbilityImpl implements PasswordAbility`、`TokenInterceptor implements HandlerInterceptor`、`WebMvcConfig implements WebMvcConfigurer` 等 |
| `import` | 356 | 导入类/包 | 每个源码文件顶部 |
| `int` | 40 | 整型 | `page`/`size` 参数、错误码、状态码、`ApiResponse.code` |
| `interface` | 14 | 接口声明 | `AccountFacade`、`AccountCmdFacade`、`AccountQueryFacade`、`AccountDomainFacade`、`AccountRepository`、`PasswordAbility`、`TokenAbility`、`SmsAbility` 等 |
| `long` | 6 | 长整型 | `AccountRepositoryImpl.save` 的 `long now`；`JwtTokenAbilityImpl` 的 `expireMinutes`/时间戳；`PageResult.total` |
| `new` | 52 | 创建对象/数组 | `new Account()`、`new BizException(...)`、`new ThreadLocal<>()`、`new BCryptPasswordEncoder()` |
| `package` | 71 | 包声明 | 每个源码文件第一行 |
| `private` | 125 | 私有成员 | 字段、构造器、内部辅助方法 |
| `public` | 184 | 公共成员 | 接口方法、Controller/Facade/Service 方法 |
| `return` | 81 | 返回值 | 各方法返回语句 |
| `static` | 53 | 静态成员 | 常量、`AccountDomainService` 静态方法、`Password.of`/`Phone.of`/`PageResult.of`、`ResponseUtil.success`、`INSTANCE` |
| `super` | 1 | 调用父类构造器 | `BizException(UserServiceErrorCode)` 中 `super(errorCode.getMessage())` |
| `this` | 23 | 当前实例引用 | 构造器中 `this.code = ...`、`this.abilities = ...` |
| `throw` | 17 | 抛出异常 | 各层 `throw new BizException(UserServiceErrorCode.XXX)` |
| `throws` | 2 | 方法声明受检异常 | `TokenInterceptor.preHandle(...) throws IOException`、`writeUnauthorized(...) throws IOException` |
| `try` | 4 | 尝试代码块 | 改密原密码校验、`SmsProxy` 降级、`TokenInterceptor` 解析、`UserTypeEnum.from` 解析 |
| `void` | 25 | 无返回值 | `updateStatus`、`changePassword`、`afterCompletion`、`main` 等 |

### B2 未出现的关键字（23 个）

`assert`、`break`、`byte`、`case`、`char`、`const`、`continue`、`do`、`double`、`else`、`finally`、`float`、`goto`、`instanceof`、`native`、`protected`、`short`、`strictfp`、`switch`、`synchronized`、`transient`、`volatile`、`while`

> 这 23 个只是在本范围代码里没出现，不代表 Java 不用；例如测试代码中会出现 `assert`，其他模块可能出现 `protected`、`else`、`switch` 等。

### B3 字面量、上下文关键字与注解（不是关键字，但容易混）

- **字面量**：`true`（19 次，如 `@EqualsAndHashCode(callSuper = true)`、`@Builder(disableBuilder = true)`）、`false`（6 次，如 `@RequestParam(... required = false)`）、`null`（62 次，判空、`Optional.orElse(null)` 等）。它们是字面量，不是关键字。
- **上下文关键字**：`var`、`record`、`sealed`、`permits`、`yield`、`module`、`requires`、`exports`、`opens`、`uses`、`provides`、`to`、`with`、`when` 等在本范围代码中均未出现。
- **`_`**：Java 9+ 的保留标识符，本范围未使用。
- **注解**（`@` 开头，不是关键字）：
  - Web/校验/Swagger：`@RestController`、`@RequestMapping`、`@PostMapping`、`@GetMapping`、`@PutMapping`、`@RequestBody`、`@PathVariable`、`@RequestParam`、`@Valid`、`@Tag`、`@Operation`、`@Parameter`、`@SecurityRequirements`、`@Schema`、`@NotBlank`、`@NotNull`
  - Spring：`@Service`、`@Component`、`@Repository`、`@Configuration`、`@Bean`、`@Value`、`@RestControllerAdvice`、`@ExceptionHandler`、`@Override`
  - MyBatis/MapStruct/Lombok：`@Mapper`、`@MapperScan`、`@TableName`、`@TableId`、`@Data`、`@NoArgsConstructor`、`@AllArgsConstructor`、`@EqualsAndHashCode`、`@Slf4j`、`@Mapping`、`@MappingTarget`、`@AfterMapping`、`@Builder`
  - Feign/启动：`@FeignClient`、`@SpringBootApplication`、`@EnableDiscoveryClient`

## C. 全量符号清单

### C1 user-service-common

| 类/枚举 | 成员 |
|---|---|
| `UserApiConstants` | 见 A3.3；account 相关路径常量全部列于上表 |
| `AuthConstants` | 见 A3.3 |
| `PageConstants` | 见 A3.3 |
| `SmsConstants` | 见 A3.3 |
| `AbilityConstants`（在 domain 模块） | `JWT`、`BCRYPT` |
| `AccountDTO` | `accountId`、`account`、`name`、`phone`（脱敏）、`status`、`role` |
| `PageResult<T>` | 字段 `list`、`total`、`page`、`size`；静态方法 `of(List<T>, long, int, int)` |
| `ApiResponse<T>` | 字段 `code`、`message`、`data` |
| `UserStatusEnum` | 枚举值 `ENABLED(1)`、`DISABLED(0)`；字段 `code`；`getCode()`、`from(Integer)` |
| `UserTypeEnum` | 枚举值 `BUYER`、`SELLER`；`from(String)` |
| `UserServiceErrorCode` | 全部枚举值见 A3.2；字段 `code`、`message`；`getCode()`、`getMessage()` |
| `BizException` | 字段 `code`；构造器 `BizException(UserServiceErrorCode)`；`getCode()`；继承 `RuntimeException` |
| `MaskUtil` | 常量见 A3.3；静态方法 `maskPhone(String)` |
| `ResponseUtil` | `SUCCESS_CODE=0`、`SUCCESS_MESSAGE="success"`；`success(T)`、`success()`、`error(UserServiceErrorCode)`、`error(int, String)` |

### C2 user-service-client

| 类/接口 | 成员 |
|---|---|
| `AccountFacade` | `@FeignClient(name = "user-service", contextId = "accountFacade")`；`create(CreateAccountRequest)`：`POST /api/accounts/create`；`login(LoginRequest)`：`POST /api/accounts/login`；`detail(Long accountId)`：`GET /api/accounts/{accountId}`；`page(int page, int size, String keyword, Integer status)`：`GET /api/accounts/page`；`updateStatus(Long accountId, UpdateStatusRequest)`：`PUT /api/accounts/{accountId}/status`；`changePassword(Long accountId, ChangePasswordRequest)`：`PUT /api/accounts/{accountId}/password`；`sendSmsCode(SmsCodeRequest)`：`POST /api/accounts/sms-code` |
| `CreateAccountRequest` | `account`、`password`、`name`、`phone`、`role` |
| `LoginRequest` | `account`、`password` |
| `ChangePasswordRequest` | `oldPassword`、`newPassword` |
| `UpdateStatusRequest` | `status` |
| `SmsCodeRequest` | `phone` |
| `AccountResponse` | `accountId`、`account`、`name`、`phone`、`status`、`role` |
| `LoginResponse` | `token`、`accountId`、`userId`、`role`、`name` |
| `SmsCodeResponse` | `code` |

### C3 user-service-application

| 类/接口 | 成员 |
|---|---|
| `AccountController` | 注入 `AccountFacade`；`create(CreateAccountRequestVO)`、`login(LoginRequestVO)`、`detail(Long accountId)`、`page(int page, int size, String keyword, Integer status)`、`updateStatus(Long accountId, UpdateStatusRequestVO)`、`changePassword(Long accountId, ChangePasswordRequestVO)`、`sendSmsCode(SmsCodeRequestVO vo)`；私有 `toVOPage(...)` |
| `CreateAccountRequestVO` | `account`、`password`、`name`、`phone`、`role`（`@Schema`/`@NotBlank`） |
| `LoginRequestVO` | `account`、`password` |
| `ChangePasswordRequestVO` | `oldPassword`、`newPassword` |
| `UpdateStatusRequestVO` | `status`（`@NotNull`） |
| `SmsCodeRequestVO` | `phone` |
| `AccountResponseVO` | `accountId`、`account`、`name`、`phone`、`status`、`role` |
| `LoginResponseVO` | `token`、`accountId`、`userId`、`role`、`name` |
| `SmsCodeResponseVO` | `code` |
| `AccountRequestConverter` | `INSTANCE`；`toRequest(LoginRequestVO)`、`toRequest(CreateAccountRequestVO)`、`toRequest(ChangePasswordRequestVO)`、`toRequest(UpdateStatusRequestVO)`、`toRequest(SmsCodeRequestVO)` |
| `AccountVOConverter` | `INSTANCE`；`toVO(LoginResponse)`、`toVO(AccountResponse)`、`toVO(SmsCodeResponse)` |
| `AccountConverter` | `INSTANCE`；`toResponse(Account)`、`toDTO(Account)`；`default fillResponse(Account, @MappingTarget AccountResponse)`、`default fillDTO(Account, @MappingTarget AccountDTO)`（手机号脱敏、状态码、角色名） |
| `AccountFacadeImpl` | 注入 `AccountCmdFacade`、`AccountQueryFacade`；实现 `create`、`login`、`detail`、`page`、`updateStatus`、`changePassword`、`sendSmsCode`；启停/改密时 `UserContextHolder.get()` 做本人校验 |
| `AccountCmdFacade` | `login(LoginRequest)`、`create(CreateAccountRequest)`、`changePassword(Long, ChangePasswordRequest)`、`updateStatus(Long, Integer)`、`sendSmsCode(SmsCodeRequest)` |
| `AccountCmdFacadeImpl` | 注入 `AccountDomainFacade`、`PasswordAbilityProvider`、`TokenAbilityProvider`、`SmsAbility`；`login`、`create`、`changePassword`（TODO）、`updateStatus`（TODO）、`sendSmsCode` |
| `AccountQueryFacade` | `detail(Long)`、`page(int, int, String, Integer)` |
| `AccountQueryFacadeImpl` | 注入 `AccountDomainFacade`；`detail`、`page`（TODO） |
| `AccountDomainFacade` | `getByAccount(String)`、`getById(Long)`、`create(Account)`、`updateStatus(Long, UserStatusEnum)`、`changePassword(Long, String, String, PasswordAbility)`、`page(int, int, String, Integer)` |
| `AccountDomainFacadeImpl` | 注入 `AccountRepository`；实现以上 6 个方法；`changePassword` 内做原密码校验并转 `PASSWORD_ERROR` |
| `PasswordAbilityProvider` | 字段 `List<PasswordAbility> abilities`；`getDefault()`（取 `bcrypt`）、`get(String provider)` |
| `TokenAbilityProvider` | 字段 `List<TokenAbility> abilities`；`getDefault()`（取 `jwt`）、`get(String provider)` |
| `TokenInterceptor` | 注入 `TokenAbilityProvider`、`ObjectMapper`；`preHandle(HttpServletRequest, HttpServletResponse, Object)`、`afterCompletion(...)`、私有 `writeUnauthorized(HttpServletResponse)` |
| `UserContextHolder` | 静态 `ThreadLocal<UserContext> HOLDER`；静态 `set(UserContext)`、`get()`、`clear()` |
| `WebMvcConfig` | 注入 `TokenInterceptor`；`addInterceptors(InterceptorRegistry)`，拦截 `/api/**`，放行 `ACCOUNT_LOGIN`、`ACCOUNT_SMS_CODE`、`BUYER_REGISTER`、`SELLER_REGISTER` |
| `GlobalExceptionHandler` | `handleBiz(BizException)`、`handleDuplicate(DuplicateKeyException)`、`handleValidation(MethodArgumentNotValidException)`、`handleOther(Exception)`；私有 `toStatus(int)` |
| `OpenApiConfig` | 常量 `API_TITLE`、`API_VERSION`、`API_DESCRIPTION`、`SECURITY_SCHEME_DESCRIPTION`；`@Bean userServiceOpenApi()`（注册 Bearer JWT 安全方案） |

### C4 user-service-domain

| 类/接口 | 成员 |
|---|---|
| `Account`（extends `BaseEntity`） | 字段 `AccountInfo accountInfo = new AccountInfo()` |
| `AccountInfo` | `accountId`、`account`、`password`（Password）、`name`、`phone`（Phone）、`status`（UserStatusEnum）、`role`（UserTypeEnum） |
| `Password` | 字段 `hash`；`of(String)`、`matches(String raw, PasswordAbility ability)` |
| `Phone` | 字段 `value`；`of(String)` |
| `UserContext` | `accountId`、`userId`、`role`、`name` |
| `BaseEntity`（abstract） | `public static final int INITIAL_VERSION = 0`；`id`、`createdAt`、`updatedAt`、`version` |
| `AccountRepository` | `findByAccount(String)`、`findById(Long)`、`findByIds(Collection<Long>)`、`page(int, int, String, Integer)`、`save(Account)`、`update(Long, Consumer<Account>)`、`updateStatus(Long, UserStatusEnum)`、`updatePassword(Long, String)`、`existsByAccount(String)` |
| `AccountDomainService`（final，私有构造器） | `normalizeAccount(String)`：trim，空抛 `ACCOUNT_EMPTY`；`assertEnabled(Account)`：禁用抛 `ACCOUNT_DISABLED`；`verifyPassword(Account, String, PasswordAbility)`：失败抛 `LOGIN_FAILED`；`changePassword(Account, String, PasswordAbility)`：BCrypt 后写 `Password`；`checkLogin(Account, String, PasswordAbility)`：依次判空、启用、密码 |
| `AbilityProviderAware` | `String provider()` |
| `PasswordAbility`（extends `AbilityProviderAware`） | `String encode(String raw)`、`boolean matches(String raw, String hash)` |
| `TokenAbility`（extends `AbilityProviderAware`） | `String issue(UserContext)`、`UserContext parse(String token)` |
| `SmsAbility` | `String sendCode(String phone)` |
| `AbilityConstants` | `JWT = "jwt"`、`BCRYPT = "bcrypt"` |

### C5 user-service-infrastructure-port

| 类 | 成员 |
|---|---|
| `BCryptPasswordAbilityImpl` | 字段 `BCryptPasswordEncoder encoder = new BCryptPasswordEncoder()`；`provider()`、`encode(String)`、`matches(String, String)` |
| `JwtTokenAbilityImpl` | 字段 `SecretKey key`、`long expireMinutes`；构造器 `@Value("${app.jwt.secret}")`、`@Value("${app.jwt.expire-minutes:120}")`；`provider()`、`issue(UserContext)`（subject=accountId，claims=userId/role/name，iat/exp，HS256 签名）、`parse(String)`（验签/过期后还原 `UserContext`） |
| `SmsAbilityImpl` | 字段 `SmsProxy smsProxy`；`sendCode(String phone)`：组装 `SmsSendRequest` → `smsProxy.send` → 取 `code` |
| `SmsProxy` | 字段 `RestClient restClient`、`String url`；`@Value("${app.sms.url:...}")`；`send(SmsSendRequest)`：POST 外部短信服务，异常降级返回 `MOCK_CODE` |
| `SmsSendRequest` | `phone` |
| `SmsSendResponse` | `code` |

### C6 user-service-infrastructure

| 类 | 成员 |
|---|---|
| `AccountPO` | `@TableName("account")`；`@TableId(AUTO) id`、`account`、`passwordHash`、`name`、`phone`、`status`、`role`、`createdAt`、`updatedAt`、`version` |
| `AccountMapper` | `interface AccountMapper extends BaseMapper<AccountPO>` |
| `AccountPOConverter` | `INSTANCE`；`toPO(Account)`、`toDomain(AccountPO)`；`default toPassword(String)`、`toPhone(String)`、`toStatus(Integer)`、`fromStatus(UserStatusEnum)`、`toRole(String)`、`fromRole(UserTypeEnum)`；`@Mapping` 把 `accountInfo.*` 映射到 PO 字段 |
| `AccountRepositoryImpl` | 注入 `AccountMapper`；实现 `AccountRepository` 全部 9 个方法：`findByAccount`（`selectOne(eq account)`）、`findById`（`selectById`）、`findByIds`（`selectBatchIds`）、`page`（`like account/name`、`eq status`、`orderByDesc id`、`selectPage`）、`save`（`toPO`→校验 id 为 null→设置时间/版本→`insert`→回填 id/时间/版本）、`update`（`findById`→深拷贝→`Consumer`→字段 diff→`updateById`）、`updateStatus`（局部 PO）、`updatePassword`（局部 PO）、`existsByAccount`（`selectCount > 0`） |
| `MybatisPlusConfig`（相关） | `@MapperScan("...infrastructure.db.mapper")`；`@Bean mybatisPlusInterceptor()` 注册 `PaginationInnerInterceptor(DbType.MYSQL)` |

### C7 server 与数据库

- `UserServiceApplication`：`@SpringBootApplication(scanBasePackages = "com.xingyun.training.user")`、`@EnableDiscoveryClient`、`main(String[])`。
- 配置：`bootstrap-local.yml` 提供 `app.jwt.secret`、`app.jwt.expire-minutes=120`；`nacos/user-service.yml` 提供 dev 环境的 `app.jwt.secret`、`app.jwt.expire-minutes=120`；`app.sms.url` 未配置时用 `SmsConstants.DEFAULT_URL`。
- `schema.sql`：`account` 表字段与 A2.1 一致；唯一索引 `uk_account(account)`、`uk_account_phone(phone)`；另有 `buyer`、`seller` 表（各自 `uk_buyer_account(account_id)`、`uk_seller_account(account_id)`）。

**SQL/数据库关键字（account 表相关）**：

- DDL：`DROP TABLE IF EXISTS`、`CREATE TABLE`、`BIGINT`、`AUTO_INCREMENT`、`PRIMARY KEY`、`VARCHAR`、`NOT NULL`、`DEFAULT`、`TINYINT`、`INT`、`CREATE UNIQUE INDEX`。
- 运行期由 MyBatis-Plus 生成的 SQL 关键字/子句：`SELECT`、`INSERT`、`UPDATE`、`SET`、`WHERE`、`AND`、`OR`、`LIKE`、`ORDER BY`、`DESC`、`LIMIT`。
- 使用的 Wrapper/Mapper 方法：`eq`、`like`、`or`、`and`、`orderByDesc`、`selectOne`、`selectById`、`selectBatchIds`、`selectPage`、`selectCount`、`insert`、`updateById`。

### C8 相关测试类（不在关键字扫描范围内）

`AccountConverterTest`、`AccountCmdFacadeImplTest`、`AccountPOConverterTest`、`AccountDomainServiceTest`、`UserStatusEnumTest`、`BCryptPasswordAbilityImplTest`、`JwtTokenAbilityImplTest`、`SmsCodeIntegrationTest`、`BuyerRegisterIntegrationTest`、`UserServiceApplicationTests`。
