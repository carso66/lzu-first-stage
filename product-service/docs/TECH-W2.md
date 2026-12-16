# 【技术方案】第一阶段训练 · 商品服务（W2 商品域）V1.0

> 作者：任宇航　｜　日期：2026-12-16　｜　对齐文档：商品服务 PRD V1.1、W2 商品域与跨服务调用课件、DDD 与工程规范

## 1. 文档说明

- 涉及项目：`product-service`（商品域，端口 `8082`），跨服务依赖 `user-service`（用户域，端口 `8081`）。
- 本文覆盖 W2 商品域的**类目、属性模板、商品（SPU+SKU）发布/上下架/查询、内部 SKU 查询与条件更新扣库存**，以及 **Nacos + OpenFeign Token 透传**的卖家身份校验和 **多线程防超卖**。
- 本文以**当前已提交骨架**（`domain.model` 包结构）为基础扩展，不重命名既有骨架包，保证增量、可回滚。
- 阅读对象：导师评审（S1→S2 契约冻结、S3 代码走查）与本人实现。

## 2. 术语

| 术语 | 说明 |
|---|---|
| Category（类目） | 以父类目编号组织多级目录，如「服装 → 上衣 → T 恤」 |
| AttributeTemplate（属性模板） | 挂在类目下的属性定义，声明属性名、可选值、是否规格维度、是否必填 |
| Product（SPU） | 商品共性信息：名称、所属类目、属性值、上下架状态 |
| Sku（SKU） | 可售规格：规格描述、单价（分）、库存（件）、启停状态；交易查价与扣库存的最小单元 |
| Price / Stock | SKU 单价值对象（整数「分」，> 0）与库存值对象（非负整数「件」） |
| 交易快照 | 交易侧下单时留存的商品信息，下架/调价不影响历史订单 |

## 3. 需求与范围

依据 [PRD](PRD.md) 与 [W2 课程](../../course/weeks/W2-商品域与跨服务调用.md)：

- **做**：类目新增/修改/树查询（同级不重名、父级须启用、改父级防成环）；属性模板新增/列表（同类目不重名）；商品发布（卖家校验、类目/必填属性/SKU 校验）、详情、分页、上/下架；内部 SKU 查询与条件更新扣库存；Nacos+OpenFeign 透传 Token 校验卖家。
- **不做**：品牌管理、营销促销价/优惠券、多仓库存、自动生成多规格组合矩阵、图片/富文本存储、Seata 分布式事务、Redis 分布式锁。

### 对外接口清单（10 公开 + 2 内部）

| 方法 | 路径 | 说明 | 关键错误码 |
|---|---|---|---|
| POST | `/api/categories` | 新增类目（同级不重名、算 level） | 400 / 4001 / 4002 |
| PUT | `/api/categories/{id}` | 修改类目（改父级防成环） | 400 / 4001 / 4002 / 4003 |
| GET | `/api/categories/tree` | 类目树（O(N) 一次查询组装） | 401 |
| POST | `/api/attribute-templates` | 新增属性模板（同类目属性名不重） | 4001 / 409 |
| GET | `/api/attribute-templates` | 属性模板列表（可选 `categoryId`） | 401 |
| POST | `/api/products` | 发布商品（卖家/类目/必填属性/SKU） | 400 / 403 / 4001 / 4004 |
| GET | `/api/products/{id}` | 商品详情（SPU + 全部 SKU） | 4101 |
| GET | `/api/products/page` | 商品分页（keyword/status/categoryId） | 400 / 401 |
| PUT | `/api/products/{id}/on` | 上架（复检类目/必填属性/可用 SKU） | 403 / 400 / 4101 / 4004 |
| PUT | `/api/products/{id}/off` | 下架（直接置 OFF） | 403 / 4101 |
| GET | `/internal/skus/{skuId}` | 内部 SKU 查询（供 W3 支付域） | 4201 |
| POST | `/internal/skus/{skuId}/deduct` | 内部条件更新扣库存 | 400 / 4201 / 4202 |

### 错误码与 HTTP 映射

| 业务码 | 枚举 | 含义 | HTTP |
|---|---|---|---|
| 400 | PARAM_ERROR | 参数/业务规则不满足 | 400 |
| 401 | UNAUTHORIZED | 未登录或 token 失效 | 401 |
| 403 | FORBIDDEN | 非卖家或卖家被禁用 | 403 |
| 4001 | CATEGORY_NOT_FOUND | 类目不存在 | 404 |
| 4002 | CATEGORY_NAME_EXISTS | 同级类目重名 | 409 |
| 4003 | CATEGORY_CYCLE | 类目父级成环 | 400 |
| 4004 | ATTRIBUTE_REQUIRED | 必填属性缺失 | 400 |
| 409 | CONFLICT | 同类目属性名重复 | 409 |
| 4101 | PRODUCT_NOT_FOUND | 商品不存在 | 404 |
| 4201 | SKU_NOT_FOUND | SKU 不存在 | 404 |
| 4202 | STOCK_NOT_ENOUGH | 库存不足 | 409 |

## 4. 领域模型与聚合边界

三个聚合通过 ID 关联，互不持有对方实体，保证边界清晰：

| 聚合根 | 聚合内对象 | 对应表 | 关键规则 |
|---|---|---|---|
| `Category` | — | `category` | 顶级 `parentId=0`、`level=1`；子类目 `level=父.level+1`；父级须启用；同级不重名（4002）；改父级防成环（4003） |
| `AttributeTemplate` | — | `attribute_template` | 所属类目须存在（4001）；同类目属性名唯一（409）；`skuDimension` 与 `required` 独立标记 |
| `Product` | `Sku` 实体、`Price`、`Stock` 值对象 | `product` + `sku` | 发布须启用卖家、启用类目、必填属性齐全（4004）、≥1 SKU、价格为正整数分、库存非负；上架复检 |

### 4.1 值对象

- `Price.of(Long cents)`：`null` 或 `<= 0` 抛 `PARAM_ERROR`；金额一律 `Long` 分，**严禁 `double`**。
- `Stock.of(Integer quantity)`：`null` 或 `< 0` 抛 `PARAM_ERROR`；允许 0 库存（可上架但不可扣减成功）。

### 4.2 状态

| 对象 | 状态 | 变化 |
|---|---|---|
| 类目 | `1` 启用 / `0` 禁用 | 禁用后不能作为新父级、不能用于新发布/上架 |
| 商品 | `DRAFT` 草稿 / `ON` 已上架 / `OFF` 已下架 | 发布写 `DRAFT`；草稿或已下架通过复检转 `ON`；下架写 `OFF` |
| SKU | `1` 启用 / `0` 禁用 | 发布默认 `1`；扣至 0 保留启停状态 |

## 5. 分层结构与关键类

沿用既有骨架包结构，按 DDD「先定义、后实现」补齐：

```
product-service
├── -common        错误码/异常/枚举/PageResult/ApiResponse + JsonUtils(常量:CategoryConstants)
├── -client        对外 Feign 契约 ProductFacade + Request/Response
├── -domain        零 Spring/零 MyBatis：model(聚合/实体/值对象) + repository 接口 + service 静态规则 + ability 端口
├── -application   controller + facade(ProductFacadeImpl=@Service) + cmd/query/domain 门面 + 静态 INSTANCE Converter
├── -infrastructure MyBatis-Plus：PO/Mapper/POConverter/RepositoryImpl + 分页配置
├── -infrastructure-port  UserAbilityImpl + UserProxy(Feign) + UserFeignConfiguration(Token 透传)
└── -server        启动类(@EnableFeignClients) + 配置 + schema.sql
```

| 层 | 关键类 | 职责 |
|---|---|---|
| Controller | `CategoryController` / `AttributeTemplateController` / `ProductController` / `SkuController` | HTTP 入口、`@Valid` 参数校验、调用 Facade、返回 `ApiResponse` |
| Facade | `ProductFacadeImpl`（仅 `@Service`） | 编排读写门面、包装成功响应；**不再承担 @RestController** |
| CmdFacade | `CategoryCmdFacadeImpl` / `AttributeTemplateCmdFacadeImpl` / `ProductCmdFacadeImpl` | 跨聚合写编排；商品写用 `TransactionTemplate`/`@Transactional` 管理本地事务；卖家校验在事务外 |
| QueryFacade | `CategoryQueryFacadeImpl` / `AttributeTemplateQueryFacadeImpl` / `ProductQueryFacadeImpl` | 树 O(N) 组装、列表、分页、SKU 查询与契约对象转换 |
| DomainFacade | `CategoryDomainFacadeImpl` / `AttributeTemplateDomainFacadeImpl` / `ProductDomainFacadeImpl` | 每个门面只操作一个聚合；解包 `Optional`、防环/层级/唯一性落地、条件扣减 |
| DomainService | `CategoryDomainService` / `AttributeTemplateDomainService` / `ProductDomainService` | 纯静态规则：创建/校验/防成环/发布与上架校验/扣减数量校验 |
| Converter | `CategoryConverter` / `AttributeTemplateConverter` / `ProductConverter` / `*POConverter` | 手写静态 `INSTANCE`（`final class` + `INSTANCE`，不交给 Spring 注入；行为与 MapStruct 一致，规避本机编译器对注解生成类的差异） |
| Repository | `*RepositoryImpl` | 单表 Mapper 读写 + SKU 批量回填 + 条件更新扣库存 |
| Ability | `UserAbility` / `UserAbilityImpl` / `UserProxy` | 跨服务校验卖家；`UserProxy` 适配 `user-service-client` 契约 |

**分层红线**：`domain` 无 Spring/MyBatis；VO/Request/Domain/PO 不混用；同层不互调；Controller 只做 HTTP，`ProductFacadeImpl` 不带 `@RestController`。

## 6. 表结构

商品库 `mall_product`，四表自增主键、时间戳毫秒。约束见 `schema.sql`。

### category

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键自增 |
| parent_id | bigint | 父类目 ID，非空，顶级 0 |
| name | varchar(64) | 类目名，非空 |
| level | int | 层级，默认 1 |
| sort | int | 同级排序，默认 0 |
| status | tinyint | 启停，默认 1 |
| created_at / updated_at / version | bigint / bigint / int | 审计与版本 |

唯一约束 `uk_category_parent_name(parent_id, name)`（同级不重名，兼作父级查询索引）。

### attribute_template

| 字段 | 类型 | 说明 |
|---|---|---|
| id / category_id / name | bigint / bigint / varchar(64) | 主键 / 所属类目 / 属性名 |
| options | text | 可选值，JSON 字符串数组 |
| sku_dimension | tinyint | 是否规格维度，默认 0 |
| required_flag | tinyint | 是否必填，默认 0（领域字段 `required`） |
| created_at / updated_at / version | — | 审计与版本 |

唯一约束 `uk_attribute_category_name(category_id, name)`（同类目属性名唯一）。

### product

| 字段 | 类型 | 说明 |
|---|---|---|
| id / name / category_id | bigint / varchar(128) / bigint | 主键 / 名称 / 所属类目 |
| status | varchar(16) | DRAFT / ON / OFF |
| attributes | text | 属性值，JSON 对象 |
| created_at / updated_at / version | — | 审计与版本 |

索引 `idx_product_category_status(category_id, status)`。

### sku

| 字段 | 类型 | 说明 |
|---|---|---|
| id / product_id | bigint / bigint | 主键 / 所属商品 |
| spec | varchar(128) | 规格描述 |
| price | bigint | 单价（分），`Price` 校验 |
| stock | int | 剩余件数，`Stock` 校验 |
| status | tinyint | 启停，默认 1 |
| created_at / updated_at / version | — | 审计与版本 |

索引 `idx_sku_product(product_id)`。

## 7. 核心流程

### 7.1 发布商品（含跨服务卖家校验 + 本地事务）

```mermaid
sequenceDiagram
    actor S as 卖家
    participant C as ProductController
    participant F as ProductFacadeImpl
    participant A as ProductCmdFacadeImpl
    participant U as UserAbility/UserProxy(Feign)
    participant US as user-service(8081)
    participant K as CategoryDomainFacade
    participant T as AttributeTemplateDomainFacade
    participant D as ProductDomainService
    participant R as ProductRepository

    S->>C: POST /api/products（Bearer Token）
    C->>F: createProduct(request)
    F->>A: create(request)
    A->>A: requireEnabledSeller()：读 UserContext 角色，必须 SELLER
    A->>U: isSellerEnabled(accountId)（事务外）
    Note over U,US: Nacos 发现 + RequestInterceptor 透传 Authorization
    U->>US: GET /api/sellers/account/{accountId}
    US-->>U: 卖家详情 / 404
    U-->>A: 存在且启用 → true
    alt 非卖家 / 卖家禁用 / 不存在
        A-->>S: 403，未开启本地事务
    else 卖家合法
        Note over A,R: TransactionTemplate 本地事务（仅商品库）
        A->>K: getById(categoryId)（不存在 4001）
        A->>T: listByCategory(categoryId)
        A->>A: buildProduct()：Price.of/Stock.of 校验，状态 DRAFT
        A->>D: validateForPublish(product, category, templates)
        alt 类目禁用 / 缺必填(4004) / 无 SKU / 非法价库
            D-->>A: 抛业务异常，事务回滚
        else 校验通过
            A->>R: save(product)（插入 SPU + 全部 SKU）
            R-->>A: 回填 productId/skuId
            A-->>S: 返回 ProductResponse（DRAFT，含 id）
        end
    end
```

### 7.2 类目树 O(N) 组装

```mermaid
sequenceDiagram
    participant Q as CategoryQueryFacadeImpl
    participant D as CategoryDomainFacade
    participant R as CategoryRepository
    Q->>D: findAll()
    D->>R: findAll()（1 次 SQL，按 sort、id 升序）
    R-->>D: 全部类目
    D-->>Q: List<Category>
    Q->>Q: 第一遍：转 CategoryResponse 并按 id 建 nodeMap
    Q->>Q: 第二遍：parentId=0 入 roots，否则挂到父节点 children
    Q-->>Q: 返回根列表（空数据返回空列表）
```

**复杂度**：数据库 IO = 1 次；内存组装 O(N)，彻底消除递归查库 N+1。

### 7.3 修改父类目防成环

将类目 `A(id)` 的父级改为 `P`：若 `P == 0` 直接合法（升为顶级）；否则以 `Set<Long> visited` 从 `P` 沿 `parentId` 向上追溯，遇到 `A`、重复经过节点或已有环即抛 `CATEGORY_CYCLE(4003)`；同时按新旧层级差 `delta` 平移受影响子树层级，并校验新父级启用与同级重名。

### 7.4 内部条件更新扣库存（防超卖）

```mermaid
sequenceDiagram
    participant C as 交易服务
    participant H as SkuController
    participant A as ProductCmdFacadeImpl
    participant D as ProductDomainFacade
    participant R as SkuRepositoryImpl
    participant M as SkuMapper
    C->>H: POST /internal/skus/{skuId}/deduct {quantity}
    H->>A: deductStock(skuId, quantity)
    Note over A,M: @Transactional
    A->>D: deductStock(skuId, quantity)
    D->>D: validateDeductQuantity(quantity>=1)
    D->>R: findById(skuId)
    alt SKU 不存在
        D-->>C: 4201（404）
    else 存在
        D->>R: deductStock(skuId, quantity)
        R->>M: UPDATE sku SET stock=stock-#{q} WHERE id=#{id} AND stock>=#{q} AND status=1
        M-->>R: affected rows
        alt rows == 0（并发余量不足/不可售）
            D-->>C: 4202（409）
        else rows > 0
            D-->>C: true
        end
    end
```

**为什么 `@Transactional` 仍会超卖**：「先 SELECT 再 UPDATE」期间多线程都读到 `stock=1`，各自 Java 判断通过后分别 `stock=stock-1`，最终 `-1`。本周采用**条件更新**：把校验与扣减合并为一条 `UPDATE ... WHERE stock >= quantity`，依赖 InnoDB 当前读 + 行锁原子完成；影响行数为 0 时明确抛 `STOCK_NOT_ENOUGH`，**不静默返回 false**。查询 `stock` 只代表读取时余量，不作为扣减依据。

## 8. 跨服务调用（Nacos + OpenFeign + Token 透传）

- 用户服务新增契约：`GET /api/sellers/account/{accountId}`（`SellerFacade.detailByAccountId`），复用 `SellerDomainFacade.getByAccountId`。
- 商品服务 `UserAbilityImpl` 通过 `UserProxy` 调用 `user-service-client` 的 `SellerFacade`；`UserProxy` 捕获 `FeignException.NotFound` 视为卖家不存在。
- 校验：卖家存在、`accountId` 归属一致、`status == 1(启用)` 三者缺一即拒绝发布/上架（403）。
- **Token 透传**：`UserFeignConfiguration` 注册 `RequestInterceptor`，从 `RequestContextHolder` 读取当前请求 `Authorization` 写入 `RequestTemplate.header`；因为 OpenFeign 默认**不携带**当前线程请求头。
- 直连/发现：`@FeignClient(name="user-service", url="${app.user-service.url:}")`；`url` 为空走 Nacos 服务发现，配置即直连。两类典型故障：下游无实例 → 503；未带 Token/卖家禁用 → 401/403。

## 9. 测试方案

四层 AAA 单测 + 并发实测，目标 `mvn -f product-service/pom.xml clean test` 全绿：

| 层 | 覆盖点 |
|---|---|
| 值对象 | `Price`/`Stock` 边界（null、0、负数）抛 `BizException` |
| Converter | Domain↔PO↔Response 映射：状态枚举、`options`/`attributes` JSON、SKU 列表 |
| DomainService | 类目成环(4003)、同级重名(4002)、缺必填(4004)、无可用 SKU 上架拦截、扣减数量 |
| CmdFacade（Mockito） | 卖家禁用时 `productRepository` **never** 被调用；非卖家 403 |
| 并发（`@SpringBootTest`+H2 真库） | 10 线程 `CountDownLatch` 抢 `stock=1`：恰 1 成功、9 拒绝、库内 `stock=0` |

并发测试关键断言：

```java
assertEquals(1, success.get());
assertEquals(9, rejected.get());
assertEquals(0, skuRepository.findById(skuId).orElseThrow().getStock());
```

## 10. 交付边界与遗留

- 本方案覆盖 PRD 主链路与异常/并发验收；接口、仓储、领域规则、Feign 适配、并发测试均落地。
- 遗留（可作选修）：商品分页联合索引与 `EXPLAIN` 优化；类目树缓存失效策略；商品图片/描述字段扩展；真实 Nacos 多实例联调与 W3 支付域对接的内部 SKU 契约演练。
- `ProductFacade` 的 `SkuResponse` 与 `deductStock` 契约在此冻结，供 W3 支付域直接依赖。
