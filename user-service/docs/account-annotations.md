# user-service Account 涉及的注解说明

> 范围：Account 调用链涉及的 main 源码（71 个文件，共 40 种注解）以及紧密相关的 `MybatisPlusConfig`、`Buyer`/`Seller` 聚合、启动类和 Account 相关测试。
> 注解不是 Java 关键字，但 Spring / Lombok / MapStruct / MyBatis-Plus / Swagger 都靠注解工作。

## 1. Spring 容器与依赖

| 注解 | 作用 | Account 代码中的用法 |
|---|---|---|
| `@Service` | 把一个类注册为 Spring Bean，语义上表示业务层组件（本质是 `@Component`） | `AccountFacadeImpl`、`AccountCmdFacadeImpl`、`AccountQueryFacadeImpl`、`AccountDomainFacadeImpl`、`JwtTokenAbilityImpl`、`SmsAbilityImpl` |
| `@Component` | 通用 Spring Bean 注册 | `PasswordAbilityProvider`、`TokenAbilityProvider`、`TokenInterceptor`、`BCryptPasswordAbilityImpl`、`SmsProxy` |
| `@Repository` | Spring Bean + 持久层语义（把数据库异常翻译为 Spring 的 `DataAccessException`） | `AccountRepositoryImpl` |
| `@Configuration` | 标记配置类，类里的 `@Bean` 方法会被 Spring 处理 | `WebMvcConfig`、`OpenApiConfig`、`MybatisPlusConfig` |
| `@Bean` | 把方法返回值注册为 Spring Bean | `OpenApiConfig.userServiceOpenApi()` 返回 `OpenAPI`；`MybatisPlusConfig.mybatisPlusInterceptor()` 注册分页插件 |
| `@Value` | 从配置中注入值，`:` 后是默认值 | `JwtTokenAbilityImpl`：`${app.jwt.secret}`、`${app.jwt.expire-minutes:120}`；`SmsProxy`：`${app.sms.url:...}` |
| `@Autowired` | 自动注入依赖（本项目的正式代码都用构造器注入，不写 `@Autowired`） | 只在集成测试中注入 `TestRestTemplate`、`ObjectMapper`、`ApplicationContext` |
| `@Override` | 告诉编译器“这是重写父类/接口的方法”，写错签名会编译报错 | 各 Facade/Repository/Ability 实现类上的方法 |

> 构造器注入不需要 `@Autowired`：Spring 只有一个构造器时会自动使用它。`AccountController`、`AccountFacadeImpl` 等都是构造器注入。

## 2. Web / HTTP 注解

| 注解 | 作用 | 用法 |
|---|---|---|
| `@RestController` | `@Controller` + `@ResponseBody`：方法返回值直接序列化为 JSON 响应体 | `AccountController` |
| `@RequestMapping` | 类级路径前缀，也可用于方法 | `AccountController` 类上：`@RequestMapping(UserApiConstants.ACCOUNT_BASE)` → `/api/accounts` |
| `@PostMapping` / `@GetMapping` / `@PutMapping` | 对应 HTTP 方法的映射注解（`@RequestMapping(method=...)` 的简写） | `create`/`login`/`sendSmsCode` 用 POST；`detail`/`page` 用 GET；`updateStatus`/`changePassword` 用 PUT |
| `@RequestBody` | 把请求体 JSON 反序列化为对象（Jackson） | Controller 的 `@RequestBody CreateAccountRequestVO vo` 等；`AccountFacade` 的 Feign 接口上也用它标出请求体 |
| `@PathVariable` | 读取 URL 路径变量 | `@PathVariable("accountId") Long accountId`（`UserApiConstants.VAR_ACCOUNT_ID = "accountId"`） |
| `@RequestParam` | 读取查询参数（`?page=1&size=10`） | `page`、`size`、`keyword`、`status`；`defaultValue` 取 `PageConstants` 常量，`required = false` 表示可选 |
| `@Valid` | 触发 JSR-380 Bean Validation 校验，校验失败抛 `MethodArgumentNotValidException` | `create`、`login`、`updateStatus`、`changePassword`、`sendSmsCode` 的 `@Valid @RequestBody ...VO` |
| `@RestControllerAdvice` | 全局 Controller 增强，配合 `@ExceptionHandler` 做统一异常处理；返回值直接写响应体 | `GlobalExceptionHandler` |
| `@ExceptionHandler` | 声明处理哪种异常 | `handleBiz(BizException)`、`handleDuplicate(DuplicateKeyException)`、`handleValidation(MethodArgumentNotValidException)`、`handleOther(Exception)` |

`AccountController` 的路由组合：

```text
类上 @RequestMapping("/api/accounts")
  + 方法上 @PostMapping("/create")            → POST /api/accounts/create
  + 方法上 @PostMapping("/login")             → POST /api/accounts/login
  + 方法上 @GetMapping("/{accountId}")        → GET  /api/accounts/{accountId}
  + 方法上 @GetMapping("/page")               → GET  /api/accounts/page
  + 方法上 @PutMapping("/{accountId}/status") → PUT  /api/accounts/{accountId}/status
  + 方法上 @PutMapping("/{accountId}/password") → PUT /api/accounts/{accountId}/password
  + 方法上 @PostMapping("/sms-code")          → POST /api/accounts/sms-code
```

`AccountFacade` （client 模块）上的 `@PostMapping`/`@GetMapping`/`@PutMapping`、`@RequestBody`、`@PathVariable`、`@RequestParam` 不是给本服务的 Controller 用的，而是 Feign 的 Spring MVC 契约：**其他服务**用这个接口发 HTTP 请求时，Feign 按这些注解拼出 URL、路径参数和请求体。本服务作为服务端，实际执行的是 `AccountController`。

## 3. 参数校验注解

| 注解 | 作用 | 用法 |
|---|---|---|
| `@NotBlank` | 字符串不能为 `null`、不能为空串、不能全是空白字符 | `CreateAccountRequestVO`/`CreateAccountRequest` 的 `account`、`password`、`name`、`role`；`LoginRequest*` 的 `account`、`password`；`ChangePasswordRequest*` 的两个密码；`SmsCodeRequest*` 的 `phone`（VO 与 client Request 都加了，共 18 处） |
| `@NotNull` | 对象/包装类型不能为 `null`（不检查字符串空白） | `UpdateStatusRequestVO`/`UpdateStatusRequest` 的 `status`（Integer），共 2 处 |

区别记忆：

- `@NotNull`：只判 null，适合 `Integer`、对象；
- `@NotBlank`：判 null + 空串 + 纯空格，适合 `String`；
- `@NotEmpty`：判 null + 空集合/空串，本项目未使用。

校验失败由 [GlobalExceptionHandler.java](user-service/user-service-application/src/main/java/com/xingyun/training/user/application/config/GlobalExceptionHandler.java#L38-L46) 的 `MethodArgumentNotValidException` 处理器转成 HTTP 400 + `PARAM_ERROR`，消息取第一个字段错误。

## 4. OpenAPI / Swagger 文档注解

| 注解 | 作用 | 用法 |
|---|---|---|
| `@Tag` | 给 Controller 分组、加描述 | `@Tag(name = "账号接口", description = "账号创建、登录、详情、分页、启停、改密及短信验证码")` |
| `@Operation` | 描述单个接口 | `@Operation(summary = "创建账号", description = "...")` 等 7 处 |
| `@Parameter` | 描述接口参数 | `@Parameter(description = "账号 ID", example = "1")` 等 7 处 |
| `@Schema` | 描述 DTO/VO 类或字段（说明、示例） | 8 个 account VO 上共 31 处，如 `@Schema(description = "登录账号", example = "buyer01")` |
| `@SecurityRequirements` | 覆盖全局安全要求，申请该接口不需要鉴权 | `login` 和 `sendSmsCode` 两个方法上（全局 Bearer 方案在 `OpenApiConfig` 中用代码注册，登录和短信接口需要单独清除） |

`@Schema` 只影响接口文档，不做校验；校验靠 `@NotBlank`/`@NotNull`/`@Valid`。

## 5. Lombok 注解

| 注解 | 作用 | 用法 |
|---|---|---|
| `@Data` | 生成 getter/setter、`toString`、`equals/hashCode`、required-args 构造器 | 28 个数据类：`Account`、`AccountInfo`、`Password`、`Phone`、`UserContext`、`BaseEntity`、`AccountPO`、`AccountDTO`、所有 VO、所有 client Request/Response、`ApiResponse`、`PageResult`、`SmsSendRequest/Response` 等 |
| `@NoArgsConstructor` | 生成无参构造器 | `Password`、`Phone`、`UserContext`、`ApiResponse`、`PageResult` |
| `@AllArgsConstructor` | 生成全参数构造器 | 同上 5 个类 |
| `@EqualsAndHashCode` | 生成 `equals`/`hashCode`；`callSuper = true` 表示把父类字段也算进去 | `Account`（继承 `BaseEntity`）；`Buyer`、`Seller` 也用了 |
| `@Slf4j` | 生成 `private static final Logger log` 字段 | `GlobalExceptionHandler`、`SmsProxy` 中用 `log.error`/`log.warn` |

注意：

- `Account`/`Buyer`/`Seller` 继承 `BaseEntity`，所以需要 `@EqualsAndHashCode(callSuper = true)`，否则比较时会忽略父类的 `id` 等字段，Lombok 也会给警告。
- `@Data` 只生成 **required-args** 构造器，不是全参构造器；需要全参时另加 `@AllArgsConstructor`。
- Lombok 实现位于编译期，源码中看不到生成的方法，编译后的 `.class` 里才有。

## 6. MapStruct 注解（对象转换）

| 注解 | 作用 | 用法 |
|---|---|---|
| `@Mapper`（`org.mapstruct.Mapper`） | 标记 MapStruct 转换接口，编译期生成实现类 | `AccountConverter`、`AccountRequestConverter`、`AccountVOConverter`、`AccountPOConverter` |
| `@Builder`（`org.mapstruct.Builder`） | 设置 MapStruct 的转换策略；`disableBuilder = true` 表示不使用 Builder 模式，改用无参构造 + setter 赋值 | 四个转换器上的 `@Mapper(builder = @Builder(disableBuilder = true))`。**注意这不是 Lombok 的 `@Builder`** |
| `@Mapping` | 指定目标字段与源字段的映射关系，`target` 是目标属性，`source` 是源属性路径 | `AccountConverter.toResponse`：`@Mapping(target = "accountId", source = "id")`、`@Mapping(target = "account", source = "accountInfo.account")`；`AccountPOConverter.toPO`：`@Mapping(target = "passwordHash", source = "accountInfo.password.hash")` |
| `@AfterMapping` | 在自动映射完成后执行自定义逻辑 | `AccountConverter.fillResponse` / `fillDTO`：给 `phone` 脱敏、给 `status`/`role` 填枚举对应值 |
| `@MappingTarget` | 标注 `@AfterMapping` 方法中正在被填充的目标对象参数 | `default void fillResponse(Account account, @MappingTarget AccountResponse response)` |

配合使用：

- `Mappers.getMapper(AccountConverter.class)` 获取生成类实例，保存为接口的 `INSTANCE` 静态字段（不使用 Spring 注入）；
- MapStruct 的生成实现在 `target/generated-sources/annotations/...`，例如 `AccountConverterImpl.java`、`AccountRequestConverterImpl.java`、`AccountVOConverterImpl.java`、`AccountPOConverterImpl.java`，属于编译产物，不提交到源码目录。

## 7. MyBatis-Plus / 数据库注解

| 注解 | 作用 | 用法 |
|---|---|---|
| `@Mapper`（`org.apache.ibatis.annotations.Mapper`） | 标记 MyBatis Mapper 接口，MyBatis 为它生成代理实现 | `AccountMapper`（以及 `BuyerMapper`、`SellerMapper`） |
| `@MapperScan` | 扫描指定包下的所有 Mapper 接口并批量注册代理，省去每个接口写 `@Mapper` | `MybatisPlusConfig` 上的 `@MapperScan("com.xingyun.training.user.infrastructure.db.mapper")` |
| `@TableName` | PO 对应的数据库表名 | `AccountPO`：`@TableName("account")` |
| `@TableId` | 主键字段及主键策略 | `AccountPO.id`：`@TableId(type = IdType.AUTO)`，即数据库自增主键 |

同一 simple name 的 `@Mapper` 有两个来源：`org.mapstruct.Mapper`（对象转换）和 `org.apache.ibatis.annotations.Mapper`（数据库访问），看 import 区分。本项目 `@MapperScan` 已扫描 Mapper 包，同时 `AccountMapper` 上也保留 `@Mapper` 注解。

## 8. Spring Boot / Cloud / Feign 注解

| 注解 | 作用 | 用法 |
|---|---|---|
| `@SpringBootApplication` | 组合 `@SpringBootConfiguration` + `@EnableAutoConfiguration` + `@ComponentScan`；`scanBasePackages` 指定扫描根包 | `UserServiceApplication`：`scanBasePackages = "com.xingyun.training.user"`，让各模块的 Bean 都被扫描到 |
| `@EnableDiscoveryClient` | 启用服务发现客户端（Nacos 注册/发现） | `UserServiceApplication` |
| `@FeignClient` | 声明式 HTTP 客户端：指定服务名后，接口方法可按 Spring MVC 注解映射为 HTTP 请求 | `AccountFacade`：`@FeignClient(name = "user-service", contextId = "accountFacade")`；`contextId` 用于区分同服务名的多个客户端（account/buyer/seller） |
| `@Transactional`（相关，不在 Account 类中） | 声明事务边界：方法正常结束提交，抛 RuntimeException 回滚 | `BuyerCmdFacadeImpl.register` 一次性创建 `Account` + `Buyer` 时使用 |

注意：本服务没有 `@EnableFeignClients`，因此 `AccountFacade` 在本进程里不会生成 Feign 代理；`AccountController` 注入的是实现了该接口的 `AccountFacadeImpl`（`@Service`）。`@FeignClient` 是给其他服务调用 user-service 时用的。

## 9. 测试注解（与 Account 相关的测试）

| 注解 | 作用 | 用法 |
|---|---|---|
| `@Test` | JUnit 5 标记测试方法 | 所有测试类 |
| `@SpringBootTest` | 启动完整 Spring 上下文做集成测试；`webEnvironment = RANDOM_PORT` 启动内嵌 Web 容器并随机端口 | `BuyerRegisterIntegrationTest`、`SmsCodeIntegrationTest`、`UserServiceApplicationTests` |
| `@Autowired` | 注入测试依赖 | `TestRestTemplate`、`ObjectMapper`、`ApplicationContext` |
| `@LocalServerPort` | 注入 `RANDOM_PORT` 实际分配的端口号 | 两个 Web 集成测试类 |

## 10. 容易混淆的点

1. **`@Mapper`**：MapStruct 用 `org.mapstruct.Mapper` 生成转换器实现；MyBatis 用 `org.apache.ibatis.annotations.Mapper` 生成数据库访问代理。看 import 区分。
2. **`@Builder`**：本项目的 `@Builder(disableBuilder = true)` 是 MapStruct 的 `org.mapstruct.Builder`，不是 Lombok 的 `@Builder`。
3. **`@Component` / `@Service` / `@Repository`**：本质都是 Spring Bean；`@Service` 表业务层语义，`@Repository` 额外提供持久层异常翻译。Ability 实现中 `BCryptPasswordAbilityImpl` 用 `@Component`，`JwtTokenAbilityImpl` / `SmsAbilityImpl` 用 `@Service`，都能被 Provider 的 `List<...Ability>` 收集。
4. **`@RestController` vs `@RestControllerAdvice`**：前者是 Controller（请求入口），后者是全局异常/增强处理器（不处理路由）。
5. **`@RequestMapping` vs `@GetMapping/@PostMapping`**：后者是前者指定 HTTP 方法的快捷写法。
6. **`@Valid` vs `@NotBlank/@NotNull`**：`@Valid` 负责“触发校验”，约束注解定义规则；Controller 的参数校验只有加了 `@Valid` 才生效。
7. **`@SecurityRequirements`**：无参数表示覆盖/清除全局安全要求，让登录和短信验证码接口在 Swagger 中显示为免鉴权；它不会影响真实的 `TokenInterceptor` 白名单（白名单在 `WebMvcConfig` 配置）。
8. **`@EqualsAndHashCode(callSuper = true)`**：只对继承 `BaseEntity` 的聚合根有意义，用于比较父类字段。
9. **`@FeignClient` 不等于本服务内调用**：本服务内没有 `@EnableFeignClients`，`AccountController → AccountFacadeImpl` 是本地调用。
10. **`@SpringBootApplication` 不能漏 `scanBasePackages`**：模块分成 common/client/domain/application/infrastructure/server 多个 Maven 模块，默认扫描启动类所在包会找不到其他模块的 Bean；这里显式扫 `com.xingyun.training.user`。
