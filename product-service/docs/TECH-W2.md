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
| POST | `/api/products` | 发布商品（卖家/类目/必填属性/SKU） | 400 / 401 / 403 / 4001 / 4004 / 503 |
| GET | `/api/products/{id}` | 商品详情（SPU + 全部 SKU） | 401 / 4101 |
| GET | `/api/products/page` | 商品分页（keyword/status/categoryId） | 400 / 401 |
| PUT | `/api/products/{id}/on` | 上架（复检类目/必填属性/可用 SKU） | 400 / 401 / 403 / 4001 / 4004 / 4101 / 503 |
| PUT | `/api/products/{id}/off` | 下架（直接置 OFF） | 401 / 403 / 4101 / 503 |
| GET | `/internal/skus/{skuId}` | 内部 SKU 查询（含商品状态与可售状态） | 401 / 4201 |
| POST | `/internal/skus/{skuId}/deduct` | 内部条件更新扣库存（仅 ON 商品的启用 SKU） | 400 / 401 / 4201 / 4202 |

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
| 4202 | STOCK_NOT_ENOUGH | 库存不足、所属商品非 ON 或 SKU 已禁用 | 409 |
| 503 | SERVICE_UNAVAILABLE | 用户服务无可用实例、调用超时或连接失败 | 503 |

`GlobalExceptionHandler` 除 `BizException` 外，还必须覆盖 `HttpMessageNotReadableException`、`MethodArgumentTypeMismatchException`、参数约束校验异常与 Feign 调用异常：JSON 语法/类型错误（例如价格为小数）统一映射为 `PARAM_ERROR(400)`；下游 404 仅在“按账号查卖家”场景转换为卖家不存在，连接失败、超时和无实例统一映射为 `SERVICE_UNAVAILABLE(503)`，不得落入兜底 500。下游 401/403 按原语义传递，不得误转为“卖家不存在”。

错误码统一定义在 `common/exception/ProductServiceErrorCode`，`BizException` 只接收错误码枚举，不开放原始 int 构造器或在业务代码散落自定义错误文案。唯一性坚持“业务预查 + 数据库唯一键兜底”：并发命中 `uk_category_parent_name` 时仍转换为 `CATEGORY_NAME_EXISTS(4002)`，命中 `uk_attribute_category_name` 时转换为 `CONFLICT(409)`，不得因竞争时序随机改变契约错误码。

## 4. 领域模型与聚合边界

三个聚合通过 ID 关联，互不持有对方实体，保证边界清晰：

| 聚合根 | 聚合内对象 | 对应表 | 关键规则 |
|---|---|---|---|
| `Category` | — | `category` | 顶级 `parentId=0`、`level=1`；子类目 `level=父.level+1`；父级须启用；同级不重名（4002）；改父级防成环（4003） |
| `AttributeTemplate` | — | `attribute_template` | 所属类目须存在（4001）；同类目属性名唯一（409）；`skuDimension` 与 `required` 独立标记 |
| `Product` | `Sku` 实体、`Price`、`Stock` 值对象 | `product` + `sku` | 发布须启用卖家、启用类目、必填属性齐全（4004）、≥1 SKU、价格为正整数分、库存非负；上架复检 |

### 4.1 值对象

- `Price.of(Long cents)`：`null` 或 `<= 0` 抛 `PARAM_ERROR`；金额一律 `Long` 分，**严禁 `double`**。按 W2 课件口径，0 元同样拒绝，Request 使用 `@Positive` 而不是 `@Min(0)`，避免 Bean Validation 与领域规则不一致。
- `Stock.of(Integer quantity)`：`null` 或 `< 0` 抛 `PARAM_ERROR`；允许 0 库存（可上架但 `available=false` 且不可扣减成功）。
- `Sku` 在领域模型中直接持有 `Price` / `Stock` 值对象，不得只在 CmdFacade 临时调用值对象后仍退回基本类型字段；仅 client 契约和 PO 使用 `Long` / `Integer`，由 Converter 显式完成包装与解包。

### 4.2 状态

| 对象 | 状态 | 变化 |
|---|---|---|
| 类目 | `1` 启用 / `0` 禁用 | 新增固定启用，CreateRequest 不接收无效 `status` 字段；修改仅接受 0/1；禁用前须无子类目，禁用后不能作为新父级、不能用于新发布/上架 |
| 商品 | `DRAFT` 草稿 / `ON` 已上架 / `OFF` 已下架 | 发布写 `DRAFT`；草稿或已下架通过复检转 `ON`；下架写 `OFF` |
| SKU | `1` 启用 / `0` 禁用 | 发布请求显式携带 `status` 且仅允许 0/1；DRAFT 可包含禁用 SKU，上架时另验至少 1 个启用 SKU；扣至 0 保留启停状态 |

`CommonStatus.from(...)`、`ProductStatus.from(...)` 等枚举解析必须显式处理合法值：仅接受各自定义的 0/1 或 DRAFT/ON/OFF，非法值抛 `PARAM_ERROR`，严禁将任意非 1 值静默 fallback 为禁用；`null` 的“保留原值/必填”语义由具体用例单独决定。非法输入不得产生数据库写入。

### 4.3 SKU 可售语义

商品状态、SKU 启停和库存是三个独立维度，内部契约必须同时返回，不得只用 `sku.status` 代替可售状态：

- `productStatus`：所属商品状态，取 `DRAFT` / `ON` / `OFF`。
- `status`：保留为 SKU 自身启停状态，避免破坏既有字段含义。
- `available = (productStatus == ON && status == 1 && stock > 0)`：仅用于交易侧展示和前置判断。
- 扣库存不能只依赖调用方传入的 `available`：服务端必须重新取得 SKU 所属商品，拒绝 `DRAFT` / `OFF` 商品和禁用 SKU，再通过条件更新原子校验最新库存。库存为 0 时返回实时 SKU 信息且 `available=false`，扣减则明确拒绝。
- SKU 存在性查询与库存条件更新处于同一本地事务；条件更新仍是商品状态、SKU 状态和最新库存的最终判定点，禁止以先前的 Java 库存或商品状态判断替代原子 SQL。
- 不引入商品行锁。所属商品状态、SKU 启停和库存余量必须由**同一条条件 UPDATE** 判定：除 `stock >= quantity AND status = 1` 外，增加 `EXISTS (SELECT 1 FROM product p WHERE p.id = sku.product_id AND p.status = 'ON')`。商品非 ON、SKU 禁用或库存不足都使影响行数为 0，统一按 4202 拒绝；不得只在 Java 中做普通 SELECT 预检后再无条件扣减。

### 4.4 发布字段校验

- 商品名、SKU 规格描述必须在领域层执行非 `null`、非空白校验并 `trim`；数据库字段均设为非空，不能只依赖 Bean Validation 或数据库非空约束。
- Controller 对请求体使用 `@Valid`，SKU 列表必须级联校验且每个元素非 `null`；`skus=[null]`、空列表、空价格、负库存等均在进入写编排前或领域校验时以 400 拒绝，不得出现 NPE/500。`Long price` 从契约上禁止小数，JSON 反序列化失败同样按 400 处理。
- Spring MVC 使用的同一个 `ObjectMapper` 必须显式禁用 `DeserializationFeature.ACCEPT_FLOAT_AS_INT`，防止 Jackson 默认把 `price=9900.9`、`stock=1.9`、`quantity=1.9` 静默截断为整数后通过领域校验；禁用后产生的类型解析异常统一映射为 400。
- 属性模板名称与类目名称一样，在领域边界先 `trim` 再查重和保存，避免“颜色”与“ 颜色 ”形成视觉同名模板；分页统一要求 `page>=1`、`1<=size<=100`，越界返回 400，禁止负 size 关闭分页或超大 size 拖垮批量 SKU 查询。
- 领域校验是最终写入防线，避免其他调用方绕过 Controller 后写入空白名称或非法规格。

## 5. 分层结构与关键类

沿用既有骨架包结构，按 DDD「先定义、后实现」补齐：

```
product-service
├── -common        错误码/异常/枚举/PageResult/ApiResponse + JsonUtils(常量:CategoryConstants)
├── -client        对外 Feign 契约 ProductFacade + Request/Response
├── -domain        零 Spring/零 MyBatis：model(聚合/实体/值对象) + repository 接口 + service 静态规则 + ability 端口
├── -application   controller + RequestVO/ResponseVO + facade(ProductFacadeImpl=@Service) + cmd/query/domain 门面 + MapStruct 静态 INSTANCE Converter
├── -infrastructure MyBatis-Plus：PO/Mapper/POConverter/RepositoryImpl + 分页配置
├── -infrastructure-port  UserAbilityImpl + UserProxy(Feign) + TokenAbilityImpl + UserFeignConfiguration(Token 透传)
└── -server        启动类(@EnableFeignClients) + 配置 + schema.sql
```

| 层 | 关键类 | 职责 |
|---|---|---|
| Controller | `CategoryController` / `AttributeTemplateController` / `ProductController` / `SkuController` | 仅持有 `RequestVO` / `ResponseVO`；通过 `*RequestConverter` / `*VOConverter` 与 client 契约转换；`@Valid` 参数校验后调用 Facade，零业务逻辑 |
| Facade | `ProductFacadeImpl`（仅 `@Service`） | 编排读写门面、包装成功响应；**不再承担 @RestController** |
| CmdFacade | `CategoryCmdFacadeImpl` / `AttributeTemplateCmdFacadeImpl` / `ProductCmdFacadeImpl` | 跨聚合写编排；所有多行写必须位于 CmdFacade 本地事务内，卖家远程校验在事务外 |
| QueryFacade | `CategoryQueryFacadeImpl` / `AttributeTemplateQueryFacadeImpl` / `ProductQueryFacadeImpl` | 树 O(N) 组装、列表、分页、SKU 与所属商品状态查询、契约对象转换 |
| DomainFacade | `CategoryDomainFacadeImpl` / `AttributeTemplateDomainFacadeImpl` / `ProductDomainFacadeImpl` | 每个门面只操作一个聚合；解包 `Optional`、防环/层级/唯一性落地、SKU 存在查询与条件扣减 |
| DomainService | `CategoryDomainService` / `AttributeTemplateDomainService` / `ProductDomainService` | 纯静态规则：创建/校验/防成环/发布与上架校验/扣减数量校验 |
| Converter | `*RequestConverter` / `*VOConverter` / `CategoryConverter` / `AttributeTemplateConverter` / `ProductConverter` / `*POConverter` | 必须使用 MapStruct `@Mapper(builder = @Builder(disableBuilder = true))` 与 `INSTANCE = Mappers.getMapper(...)`；禁止 Spring 注入、手写替代转换器和 `expression = "java(...)"` |
| Repository | `*RepositoryImpl` | 单表 Mapper 读写 + SKU 批量回填 + 条件更新扣库存；修改使用 Consumer 差异局部更新或语义化字段更新，禁止整对象覆盖写回；SKU 新增只经 `ProductRepository.save(Product)`，`SkuRepository` 不提供绕过聚合的独立新增入口 |
| Ability | `UserAbility` / `UserAbilityImpl` / `UserProxy`、`TokenAbility` / `TokenAbilityImpl` | 跨服务校验卖家与 JWT 技术能力隔离；接口在 domain/ability，技术实现在 infrastructure-port，禁止将 JWT 放进 DomainService 或普通 infrastructure |

**分层红线**：`domain` 无 Spring/MyBatis；VO/Request/Domain/PO 不混用；同层不互调；Controller 只做 HTTP，`ProductFacadeImpl` 不带 `@RestController`。Controller 不得直接复用 client `Request` / `Response` 作为 HTTP 出入参，DomainFacade 不得接收 Request/Response/VO/PO。

**事务约定**：类目改父级等多次写入必须在 `CategoryCmdFacadeImpl.update` 上通过 `@Transactional` 一次提交或全部回滚；商品发布/上下架为排除远程 Feign 调用，可使用 `TransactionTemplate` 显式缩小本地事务范围，内部扣库存在 CmdFacade 写方法上使用 `@Transactional`。若评审要求统一注解式事务，应拆成外层非事务编排 Bean 与内层事务写 Bean，禁止通过 `this.xxx()` 自调用规避代理。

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
| id / name / category_id | bigint / varchar(128) / bigint | 主键 / 名称（非空，领域层禁止空白）/ 所属类目 |
| status | varchar(16) | DRAFT / ON / OFF |
| attributes | text | 属性值，JSON 对象 |
| created_at / updated_at / version | — | 审计与版本 |

索引 `idx_product_category_status(category_id, status)`。

### sku

| 字段 | 类型 | 说明 |
|---|---|---|
| id / product_id | bigint / bigint | 主键 / 所属商品（非空，外键关联 `product.id`） |
| spec | varchar(128) | 规格描述，非空；领域层额外禁止空白字符串 |
| price | bigint | 单价（分），`Price` 校验 |
| stock | int | 剩余件数，`Stock` 校验 |
| status | tinyint | 启停，默认 1 |
| created_at / updated_at / version | — | 审计与版本 |

索引 `idx_sku_product(product_id)`。增加 `fk_sku_product(product_id → product.id)`（`ON DELETE RESTRICT`），与“只通过 Product 聚合新增 SKU”共同防止孤儿 SKU；测试不得绕过商品直接插入无归属 SKU。

## 7. 核心流程

### 7.1 发布商品（含跨服务卖家校验 + 本地事务）

```mermaid
sequenceDiagram
    actor S as 卖家
    participant C as ProductController
    participant F as ProductFacadeImpl
    participant A as ProductCmdFacadeImpl
    participant UA as UserAbilityImpl（经 UserAbility 接口）
    participant UP as UserProxy
    participant SF as SellerFacade（Feign）
    participant US as user-service(8081)
    participant K as CategoryDomainFacade
    participant T as AttributeTemplateDomainFacade
    participant P as ProductDomainFacade
    participant D as ProductDomainService
    participant R as ProductRepository

    S->>C: POST /api/products（Bearer Token + RequestVO）
    C->>C: @Valid（含嵌套 SKU）+ RequestVO → Request
    C->>F: createProduct(request)
    F->>A: create(request)
    A->>A: 读取 UserContext，校验角色
    alt 未登录或非 SELLER
        A-->>F: BizException(401/403)
        F-->>C: 异常向上传播
        C-->>S: 全局异常映射，未开启本地事务
    else 当前角色为 SELLER
        A->>UA: isSellerEnabled(accountId)（事务外）
        UA->>UP: findSellerByAccountId(accountId)
        UP->>SF: detailByAccountId(accountId)
        Note over SF,US: Nacos 发现 + RequestInterceptor 透传 Authorization
        SF->>US: GET /api/sellers/account/{accountId}
        US-->>SF: 卖家详情 / 401 / 403 / 404
        SF-->>UP: ApiResponse 或 FeignException
        UP-->>UA: SellerResponse/null 或异常
        UA-->>A: effectiveEnabled 校验结果或异常
        alt 卖家禁用 / 不存在 / 归属不一致
            A-->>F: BizException(403)
            F-->>C: 异常向上传播
            C-->>S: 403，未开启本地事务
        else 用户服务不可用
            A-->>F: BizException(503)
            F-->>C: 异常向上传播
            C-->>S: 503，未开启本地事务
        else 卖家合法
            Note over A,R: 本地事务（仅商品库，不包含 Feign 调用）
            A->>K: getById(categoryId)
            K-->>A: Category（不存在则抛 4001）
            A->>T: listByCategory(categoryId)
            T-->>A: List<AttributeTemplate>
            A->>A: buildProduct()：Request → Domain，状态 DRAFT
            A->>P: createDraft(product, category, templates)
            P->>D: validateForPublish(product, category, templates)
            alt 类目禁用 / 缺必填 / 无 SKU / 非法名称、规格、价格、库存或 SKU 状态
                D-->>P: BizException(400/4004)
                P-->>A: 异常向上传播，事务回滚
                A-->>F: 异常向上传播
                F-->>C: 异常向上传播
                C-->>S: 对应 400/4004，无商品写入
            else 校验通过
                P->>R: save(product)（插入 SPU + 全部 SKU）
                R-->>P: 回填 productId/skuId
                P-->>A: 已保存 Product
                A-->>F: ProductResponse（DRAFT，含 id）
                F-->>C: ApiResponse<ProductResponse>
                C-->>S: Response → ResponseVO
            end
        end
    end
```

### 7.2 类目树 O(N) 组装

```mermaid
sequenceDiagram
    actor U as 调用方
    participant C as CategoryController
    participant F as ProductFacadeImpl
    participant Q as CategoryQueryFacadeImpl
    participant D as CategoryDomainFacade
    participant R as CategoryRepository
    U->>C: GET /api/categories/tree
    C->>F: categoryTree()
    F->>Q: categoryTree()
    Q->>D: findAll()
    D->>R: findAll()（1 次 SQL，按 sort、id 升序）
    R-->>D: 全部类目
    D-->>Q: List<Category>
    Q->>Q: 创建 nodeMap 与 roots
    loop 第一遍遍历全部类目
        Q->>Q: Domain → CategoryResponse，并按 id 放入 nodeMap
    end
    loop 第二遍遍历全部类目
        Q->>Q: parentId=0 入 roots，否则挂到父节点 children
    end
    Q-->>F: 根列表（空数据返回空列表）
    F-->>C: ApiResponse<List<CategoryResponse>>
    C-->>U: Response → ResponseVO
```

**复杂度**：数据库 IO = 1 次；内存组装 O(N)，彻底消除递归查库 N+1。

### 7.3 修改父类目防成环

将类目 `A(id)` 的父级改为 `P`：若 `P == 0` 直接合法（升为顶级）；否则以 `Set<Long> visited` 从 `P` 沿 `parentId` 向上追溯，遇到 `A`、重复经过节点或已有环即抛 `CATEGORY_CYCLE(4003)`；同时按新旧层级差 `delta` 平移受影响子树层级，并校验新父级启用与同级重名。

该用例不是单行更新，必须满足以下事务与持久化约束：

1. `CategoryCmdFacadeImpl.update` 开启本地事务，在同一事务内完成目标类目读取、父级/防环/重名校验、当前节点更新以及全部后代层级更新。
2. 当前节点与后代节点任一更新失败、唯一约束冲突或运行时异常，整棵子树的修改全部回滚，禁止出现仅部分节点层级被平移的状态。
3. Repository 仅更新实际变化字段和 `updatedAt`，不得把整棵树的旧快照通过 `updateById` 全字段覆盖；同名并发冲突仍由 `uk_category_parent_name` 兜底。
4. **仅加事务不能防止并发写偏斜成环，但也不引入显式行锁**。类目改父级用例使用 `SERIALIZABLE` 事务隔离，父链读取、防环与父级启用复检、当前节点及后代更新均处于同一事务；发生序列化冲突或死锁时回滚并有界重试，第二次执行必须基于最新父链重新校验，禁止继续使用冲突前快照。单实例内额外使用公平可重入锁兜底 H2 等未实现写偏斜检测的数据库，多实例仍由数据库 `SERIALIZABLE` 隔离与冲突重试保证，不依赖 JVM 锁做跨实例互斥。该隔离级别仅限此类低频写用例，并需在 MySQL 与 H2 分别验证冲突行为。
5. 集成测试必须模拟“当前节点已更新、某个后代更新失败”，断言当前节点与全部后代的 `parentId` / `level` 均保持修改前的值。
6. 并发测试必须覆盖 A→B 与 B→A 交换父级、并发移动父子节点、修改父级与禁用父级交错：最终不得成环或保留禁用父级，树查询中节点不得因互相挂接且无根而消失。

### 7.4 内部条件更新扣库存（防超卖）

```mermaid
sequenceDiagram
    actor C as 交易服务
    participant H as SkuController
    participant F as ProductFacadeImpl
    participant A as ProductCmdFacadeImpl
    participant D as ProductDomainFacade
    participant DS as ProductDomainService
    participant P as ProductRepository（domain 接口）
    participant R as SkuRepository（domain 接口）
    participant RI as SkuRepositoryImpl
    participant M as SkuMapper
    C->>H: POST /internal/skus/{skuId}/deduct（RequestVO）
    H->>H: @Valid + RequestVO → StockDeductRequest
    H->>F: deductStock(skuId, request)
    F->>A: deductStock(skuId, quantity)
    Note over A,M: 同一本地事务：SKU 存在查询 + 商品状态/SKU 状态/库存单条条件更新
    A->>D: deductStock(skuId, quantity)
    D->>DS: validateDeductQuantity(quantity)
    DS-->>D: 通过（非法则抛 400，经原调用链返回）
    D->>P: findBySkuId(skuId)
    P-->>D: Optional<Product>（含所属商品与 SKU）
    alt SKU 不存在
        D-->>A: BizException(4201)
        A-->>F: 异常向上传播
        F-->>H: 异常向上传播
        H-->>C: 全局异常映射 4201/404
    else SKU 存在
        D->>R: deductStock(skuId, quantity)
        Note over R,RI: DomainFacade 仅注入接口，运行时由 RepositoryImpl 执行
        RI->>M: UPDATE sku SET stock=stock-q WHERE id=id AND stock>=q AND status=1 AND EXISTS (SELECT 1 FROM product p WHERE p.id=sku.product_id AND p.status='ON')
        M-->>RI: affected rows
        RI-->>D: 条件更新结果（经 SkuRepository 接口返回）
        alt rows == 0（商品非 ON、SKU 禁用或最新库存不足）
            D-->>A: BizException(4202)，事务回滚
            A-->>F: 异常向上传播
            F-->>H: 异常向上传播
            H-->>C: 全局异常映射 4202/409
        else rows > 0
            D-->>A: true
            A-->>F: true
            F-->>H: ApiResponse<Boolean>
            H-->>C: Response → ResponseVO
        end
    end
```

`ProductRepository` / `SkuRepository` 均为 domain 层接口；DomainFacade 只依赖接口，`RepositoryImpl → Mapper` 是接口后的持久化实现段。扣减 UPDATE 只写 `sku` 单表，`EXISTS` 仅作为商品状态谓词，不做跨表 JOIN 或跨表返回组装；商品与 SKU 的查询组装仍由 ProductRepository 分表查询完成。

**为什么 `@Transactional` 仍会超卖**：「先 SELECT 再 UPDATE」期间多线程都读到 `stock=1`，各自 Java 判断通过后分别 `stock=stock-1`，最终 `-1`。本周采用**条件更新**：把商品状态、SKU 状态和库存余量校验与扣减合并为一条 `UPDATE ... WHERE stock >= quantity AND status = 1 AND EXISTS (...)`，依赖 InnoDB 当前读 + 行锁原子完成；影响行数为 0 时明确抛 `STOCK_NOT_ENOUGH`，**不静默返回 false**。查询 `stock` 只代表读取时余量，不作为扣减依据。

故障复现与修复验证必须分开留证：先用仅用于实验的“先查后改”实现复现负库存并保存日志/截图，再恢复条件更新实现并运行 10 线程测试。不安全实现不得进入生产配置或作为最终交付代码。

### 7.5 供 W3 冻结的 SKU 契约

`GET /internal/skus/{skuId}` 成功时返回以下字段；即使商品为 DRAFT/OFF 或库存为 0，也返回实时信息供交易侧判断，不将“不可售”伪装成“SKU 不存在”：

| 字段 | 类型 | 冻结语义 |
|---|---|---|
| `id` / `productId` | Long / Long | SKU 与所属商品标识 |
| `spec` | String | 非空白规格描述 |
| `price` | Long | 实时单价，整数分，大于 0 |
| `stock` | Integer | 当前剩余库存，非负 |
| `status` | Integer | SKU 自身启停：1 启用、0 禁用 |
| `productStatus` | String | 所属商品状态：DRAFT、ON、OFF |
| `available` | Boolean | `productStatus == ON && status == 1 && stock > 0` 的派生值 |

`POST /internal/skus/{skuId}/deduct` 的冻结语义：

- 请求 `{ "quantity": 1 }`，数量必须为整数且至少为 1；成功返回 `data=true`。
- SKU 不存在返回 `4201/404`；商品非 ON、SKU 禁用或最新库存不足返回 `4202/409`，不得部分扣减。
- 该接口**不是幂等接口**：相同请求再次调用会再次扣减。禁止对扣库存开启 Feign 自动重试；W3 必须通过请求唯一标识、订单状态和补偿避免重复扣减，不能以本周接口代替 W3 幂等设计。

### 7.6 商品上架流程与失败终点

本图用于表达业务规则和失败终点，不替代分层调用时序。实际 HTTP 调用链与发布用例一致：`ProductController → ProductFacadeImpl → ProductCmdFacadeImpl → 各 DomainFacade → DomainService → Repository`；跨聚合查询由 CmdFacade 编排，不能由 Controller 或 DomainService 越级调用 Repository。

```mermaid
flowchart TD
    A["PUT /api/products/{id}/on"] --> B{"Token 有效且角色为 SELLER？"}
    B -->|否| X1["401/403，不写商品库"]
    B -->|是| C["事务外调用 user-service 校验卖家启用"]
    C -->|不存在或禁用| X2["403，不写商品库"]
    C -->|下游不可用| X3["503，不写商品库"]
    C -->|合法| D["进入商品库本地事务并查询商品"]
    D -->|商品不存在| X4["4101/404，事务回滚"]
    D -->|商品存在| E{"所属类目存在且启用？"}
    E -->|否| X5["4001 或 400，维持原状态"]
    E -->|是| F{"全部必填属性非空？"}
    F -->|否| X6["4004，维持原状态"]
    F -->|是| G{"至少 1 个 status=1 且 stock ≥ 0 的 SKU？"}
    G -->|否| X7["400，维持原状态"]
    G -->|是| H["仅更新 product.status=ON 与 updatedAt"]
    H --> I["提交事务并返回成功"]
```

上架的卖家远程校验仍在本地事务外；进入事务后的任一失败都必须保持商品原状态。下架仅更新商品状态，不改写历史订单，也不得通过把 SKU 库存清零来模拟下架。

## 8. 跨服务调用（Nacos + OpenFeign + Token 透传）

- 用户服务新增契约：`GET /api/sellers/account/{accountId}`（`SellerFacade.detailByAccountId`），复用 `SellerDomainFacade.getByAccountId`；成功返回 `accountId/status/effectiveEnabled`，不存在返回 404。`effectiveEnabled` 由用户服务根据“账号存在且启用、角色为 SELLER、卖家档案存在且启用”计算，避免只查 seller 表导致禁用账号的旧 Token 仍可发布。发布链路使用卖家本人 Token，路径 accountId 必须与当前登录 accountId 一致，他人查询返回 403；该契约需有本人成功、他人、不存在、Token 拦截及 account/seller 分别禁用的测试。
- 商品服务 `UserAbilityImpl` 通过 `UserProxy` 调用 `user-service-client` 的 `SellerFacade`；只有 `FeignException.NotFound` 可转换为卖家不存在，401/403 保持鉴权语义，连接失败、超时与无实例转 `SERVICE_UNAVAILABLE(503)`。
- 校验：卖家存在、`accountId` 归属一致、`effectiveEnabled == true` 三者缺一即拒绝发布/上下架（403）；任一失败分支都不得开启商品库写事务。保留 `status` 仅表示卖家档案状态，不再单独作为有效卖家的充分条件。
- **Token 透传**：`UserFeignConfiguration` 注册 `RequestInterceptor`，从 `RequestContextHolder` 读取当前请求 `Authorization` 写入 `RequestTemplate.header`；因为 OpenFeign 默认**不携带**当前线程请求头。`TokenInterceptor` 拦截 `/api/**` 与 `/internal/**`，并在 `afterCompletion` 清理 `UserContextHolder`。
- 直连/发现：`@FeignClient(name="user-service", url="${app.user-service.url:}")`；`url` 为空走 Nacos 服务发现，配置 `USER_SERVICE_URL` 时直连。默认配置关闭 Nacos，联调必须显式使用 `--spring.profiles.active=nacos`（或等价环境变量）启动并确认 user/product 两个健康实例，不能以默认 profile 的 SpringBootTest 代替。
- 故障语义：无实例、连接失败或超时统一为 503；未带/失效 Token 为 401；非卖家或卖家禁用为 403。商品发布、上下架和内部扣库存均禁止开启 Feign 自动重试，避免重复写或放大下游故障。
- 至少一次真实 `user-service + product-service + Nacos` 单实例端到端联调属于本周必修验收，需保留 Bearer Token 到达用户服务、禁用卖家无商品写入、用户服务停止后返回 503 的记录；多实例联调才是选修。

## 9. 测试方案

### 9.1 干净环境构建前置

商品 reactor 不包含 `user-service-client`，而商品域依赖本分支新增的 `SellerFacade.detailByAccountId`。干净 checkout 不得依赖开发者本机已有 SNAPSHOT，必须按以下顺序验证：

```bash
mvn -f user-service/pom.xml -pl user-service-client -am -DskipTests install
mvn -f user-service/pom.xml clean test
mvn -f product-service/pom.xml clean test
```

CI 应使用隔离 Maven 仓库或等价的干净容器执行上述命令。缺少第一步时出现的依赖解析失败不能通过保留本机缓存掩盖；PR 需附三条命令的结果。

### 9.2 测试矩阵

所有测试遵循 `// Arrange` → `// Act` → `// Assert`，测试数据相互隔离，断言业务字段、数据库状态、精确错误码或 Mock 副作用，不能只断言 HTTP 200 或空 `contextLoads`。

| 层/类型 | 必须覆盖的验收点 |
|---|---|
| 枚举、值对象与 JsonUtils | `Price`/`Stock` 的 null、0、负数；0 元拒绝；`CommonStatus`/`ProductStatus` 合法值与非法值（如 99）精确抛错；合法/非法/空 JSON 分支 |
| Converter（纯 JUnit） | 所有 Request/VO/Domain/PO Converter 直接调用 MapStruct `INSTANCE`，覆盖 null、空集合、状态、`options`/`attributes`、SKU 与值对象包装/解包；行与分支覆盖均达到 100% |
| DomainService / DomainFacade | 类目成环 4003、同级重名 4002、类目/属性不存在、缺必填 4004、名称/规格空白、无可用 SKU 上架拦截、扣减数量、SKU 不存在 4201 |
| Repository（Mockito + H2） | Consumer/语义更新只写变化字段，无变化不打 UPDATE；商品/SKU 主键回填；类目与属性唯一约束兜底；SKU 外键拒绝孤儿数据，新增 SKU 只经 Product 聚合 |
| CmdFacade（Mockito） | 非卖家 403、卖家禁用 403、用户服务故障 503；失败时 `productDomainFacade` **never** 被调用且事务内无商品写入；成功路径的编排顺序和返回值 |
| 本地事务集成 | 第二个 SKU 插入失败时 SPU 与已插 SKU 全回滚；第 N 个后代层级更新失败时类目当前节点及全部后代保持原值；上下架失败保持原状态 |
| 类目并发 | 两线程交换父级、并发移动父子节点、修改父级与禁用父级交错；验证 `SERIALIZABLE` 与冲突重试，最终不成环、不使用禁用父级且节点不会从树中消失 |
| HTTP 与鉴权 | 无 Token 访问 `/api/**`、`/internal/**` 为 401；空白商品名、`skus=[null]`、非法枚举、错误 JSON、非数字路径 ID 均为 400 且无数据库写入；确认 `ACCEPT_FLOAT_AS_INT=false`，小数价格、库存和扣减数量不得被截断接受 |
| SKU 契约状态矩阵 | DRAFT/OFF/ON × SKU 0/1 × stock 0/1：查询始终返回 `productStatus/status/available` 正确值；只有 ON + SKU 启用 + 库存充足允许扣减，其余按 4201/4202 精确拒绝 |
| 上下架与扣减竞态 | 通过同一条带 `EXISTS(product.status='ON')` 的条件 UPDATE 验证：下架先提交则影响 0 行并拒绝；扣减先成功则下架随后生效；不得出现下架提交后仍开始的新扣减 |
| 10 线程并发（`@SpringBootTest` + H2） | 预置真实 ON 商品与启用 SKU `stock=1`，双 `CountDownLatch` 同时开跑：恰 1 成功、9 个 4202、库内 stock=0；非预期异常在主线程失败，等待必须有超时 |
| 用户服务新契约 | `detailByAccountId` 本人成功、他人 403、不存在 404、无 Token 401；account 禁用与 seller 禁用均使 `effectiveEnabled=false`；商品服务 `UserProxy` 分别覆盖 401/403/404/连接失败与空响应 |
| 真实跨服务联调 | 显式启用 Nacos profile，确认两个健康实例；验证 Authorization 到达用户服务、禁用卖家无商品写入、停掉用户服务返回 503；保存 curl/日志/截图 |

### 9.3 覆盖率、故障复现与业务演示

- Converter 行/分支覆盖 100%；整体起步行覆盖不低于 70%、分支覆盖不低于 50%。提交 JaCoCo 等工具生成的报告，不以测试数量代替覆盖率。
- 按 7.4 的要求先保存“先查后改产生负库存”的故障复现证据，再交付条件更新后的 10 线程全绿结果。
- 并发测试关键断言保持：

```java
assertEquals(1, success.get());
assertEquals(9, rejected.get());
assertEquals(0, skuRepository.findById(skuId).orElseThrow().getStock().getQuantity());
```

- 对照 PRD 主流程与异常表逐项执行 Swagger/curl：三级类目 → 属性模板 → DRAFT 发布 → 上架 → 详情/分页 → SKU 查询与扣减 → 下架 → 下架后扣减拒绝，以及未登录、禁用卖家、防环、重名、缺必填和 10 抢 1。验收记录必须包含请求、HTTP 状态、业务码和关键数据库状态。

## 10. 交付边界与遗留

### 10.1 S2 / S3 门禁

- **S2 前置产物**：先提交并可逐项审查第 1–6 步定义骨架——领域模型与错误码、client Request/Response/Facade、Cmd/Query 接口、DomainFacade/DomainService 定义、Repository/PO/Mapper/schema、UserAbility，以及两张核心时序图。缺少这些产物时，不能只凭技术文档或后续实现倒推 S2 已完成契约评审。
- **S2 冻结内容**：确认 10 公开 + 2 内部接口、7.5 的 SKU 字段与错误语义、发布/上架失败终点、本地事务边界、Feign 401/403/404/503 映射后，才进入第 7–11 步实现。
- **跨服务提交顺序**：`user-service` 契约变更先独立评审、测试并合入，再由 `product-service` PR 依赖该契约；不要在同一个 W2 商品大 PR 中混入用户域实现。商品 PR 按仓储、能力、领域、编排、Controller/测试拆小，避免一次性提交数千行导致无法有效走查。
- **S3 验收门禁**：第 9 节测试与覆盖率达标，真实 Nacos/Token/503 联调通过，PRD 主流程和异常表有 Swagger/curl 证据，商品发布流程图、上架流程图与扣库存时序图可逐行讲清。仅有本机 `mvn test` 全绿不等于完成验收。

### 10.2 契约冻结与风险边界

- `ProductFacade` 的 `SkuResponse` 与 `deductStock` 以 7.5 为冻结基线，需由导师与 W3 消费方共同确认；冻结后新增字段保持向后兼容，不得静默改变 `status`、`available` 或 4202 的含义。
- 扣库存非幂等，商品可售状态与库存余量必须由同一条条件 UPDATE 原子判定，这两点必须在 W3 设计评审中显式承接；不得盲目重试，也不得退回普通 SELECT 预检加无条件更新。
- 课程现有 PRD 明确了 Token 与发布卖家校验，但没有完整定义运营角色、内部服务凭证和商品卖家归属。类目/模板运营授权、`/internal/**` 服务级授权、商品跨卖家操作边界必须在 S2 单独记录导师决策；本周不能将“有任意有效 Token”宣称为生产级权限闭环，也不能在未确认时擅自扩张用户角色体系。

### 10.3 选修遗留

- 商品分页联合索引与 `EXPLAIN` 优化；类目树缓存失效策略；商品图片/描述字段扩展。
- 真实 Nacos **多实例**联调与 W3 支付域端到端契约演练。单实例 Nacos + Feign + Token 和 SKU 契约字段评审属于必修，不在遗留范围内。
