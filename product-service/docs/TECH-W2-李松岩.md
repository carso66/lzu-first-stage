# 【技术方案】第一阶段训练 商品服务 V1.0

## 文档变更日志

| 日期 | 版本 | 改动人 | 内容 |
|---|---|---|---|
| 2026-12-15 | 1.0.0 | 李松岩 | 依据商品服务 PRD V1.1 编写 W2 评审稿，覆盖类目、属性模板、商品发布与上下架、交易查价及库存扣减 |

## 1. 术语

| 术语 | 说明 |
|---|---|
| Category | 类目。用父类目编号组织多级目录，如服装 → 上衣 → T 恤 |
| AttributeTemplate | 类目下的属性定义，规定属性名、可选值、是否必填及是否参与区分规格 |
| Product（SPU） | 一件商品的共性信息，包括名称、类目、属性和上下架状态 |
| Sku（SKU） | 商品的一种可售规格，如白色 M 码，有独立的单价、库存和启停状态 |
| Price / Stock | SKU 的单价和库存值对象，分别以分和件计量 |
| 交易快照 | 交易侧下单时保存的商品与规格信息，供后续查看历史订单 |

## 2. 需求与范围

依据 [商品服务 PRD V1.1](PRD.md)、[W2 商品域与跨服务调用](../../course/weeks/W2-商品域与跨服务调用.md) 和 [商品发布与上架业务流程图](商品发布与上架业务流程图.md)。

- 运营维护多级类目和属性模板。类目按同级排序值展示，修改父类目时校验整条上级路径。
- 卖家发布商品后得到草稿。上架时按最新类目、模板和规格复检，详情和分页均返回商品及其规格。
- 交易侧按 SKU 查价、查库存并扣减。库存为 1 件时，10 个并发请求各买 1 件，只允许 1 次扣减成功。
- W2 范围以 PRD 功能清单为准。品牌、促销、多仓、自动生成规格组合以及图片和富文本存储暂缓。PRD 目标提及商品编辑，当前接口清单仅定义发布和上下架，编辑入口待评审。

**评审状态（2026-12-15）**　四个 Controller 承接 12 条路由。三组公开门面已接入读写门面，业务方法保留占位。第 6 节描述目标流程，第 7 节列出已定义的契约，联调前提见第 14 节。

## 3. 用例

| 角色 | 用例 |
|---|---|
| 运营 | 建立“服装 → 上衣 → T 恤”三级目录，调整同级顺序，为 T 恤配置颜色、尺码、面料 |
| 卖家 | 登录后发布“纯棉短袖 T 恤”，录入白色 M 码和黑色 L 码，查看草稿、上架、筛选、下架 |
| 交易服务 | 查询白色 M 码的实时价格、库存与可售状态，购买 1 件，保存成交快照 |
| 用户服务 | 校验登录凭证，提供与当前账号关联的卖家资料和启停状态 |

## 4. 领域模型

### 4.1 聚合划分

| 聚合根 | 内部对象 | 职责 |
|---|---|---|
| Category | 父类目 ID、层级、排序、状态 | 维护单个节点，用父 ID 关联其他节点，查询时组装树 |
| AttributeTemplate | 属性名、可选值、规格维度和必填标记 | 描述所属类目应填写的属性 |
| Product | Sku 实体、Price 和 Stock 值对象 | 管理 SPU 信息、SKU 集合和上下架状态。交易按 SKU 主键执行条件扣减 |

三个聚合通过 ID 关联。类目树的 `children` 属于查询结果。商品属性用 `Map<String, String>` 保存，键为模板名，规格描述沿用 `Sku.spec`。例如商品属性可填“颜色=白色、黑色，尺码=M、L”，两个 SKU 分别记录“白色 M 码”和“黑色 L 码”。

### 4.2 关键不变性

- 顶级类目的 `parentId=0`、`level=1`。子类目的层级等于父级加 1。指定的父类目必须存在且启用，同一父级下名称唯一，节点不能挂到自身或后代下。
- 模板关联的类目必须存在，同一类目下属性名唯一。`required` 决定发布与上架时是否必填，`skuDimension` 表示该属性是否区分规格。两项分别判断。
- 发布人须为有效且启用的卖家。类目须启用，每一项必填属性都要有对应的非空白值。至少提交一个 SKU，逐项校验，任一失败则整单发布失败。
- `Price.of(Long cents)` 要求整数分且大于 0，`Stock.of(Integer quantity)` 要求非负整数，二者均拒绝空值。扣减数量另行校验，最小为 1。
- 商品上架前复查类目、必填属性及规格。至少一个启用且库存非负的 SKU 即满足规格条件。零库存允许上架，购买 1 件时扣减失败。
- 下架后交易侧停止新购，已生成订单按交易快照展示。

### 4.3 状态

| 对象 | 状态 | 变化规则 |
|---|---|---|
| 类目 | `1` 启用、`0` 禁用 | 禁用后不能作为新指定的父类目，也不能用于新发布或上架 |
| 商品 | `DRAFT` 草稿、`ON` 已上架、`OFF` 已下架 | 发布写入 DRAFT。草稿或已下架商品通过复检后转 ON。执行下架写入 OFF。上架失败保留原状态 |
| SKU | `1` 启用、`0` 禁用 | 新建请求未提供状态，沿用表默认值 1。库存扣至 0 后保留启停状态 |

## 5. 表结构

商品库为 `mall_product`。下列字段、索引和约束取自 [schema.sql](../product-service-server/src/main/resources/schema.sql)。四表均用自增主键，时间戳为毫秒。

### category

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 类目主键 |
| parent_id | bigint | 父类目 ID，非空，顶级默认 0 |
| name | varchar(64) | 类目名称，必填 |
| level | int | 层级，默认 1 |
| sort | int | 同级排序值，默认 0 |
| status | tinyint | 启停状态，默认 1 |
| created_at / updated_at | bigint | 创建、更新时间 |
| version | int | 版本号，默认 0 |

唯一约束 `uk_category_parent_name(parent_id, name)`，其索引也支持按父类目查询。

### attribute_template

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 模板主键 |
| category_id | bigint | 所属类目 ID，必填 |
| name | varchar(64) | 属性名，必填 |
| options | text | 可选值，拟按 JSON 字符串数组存储 |
| sku_dimension | tinyint | 是否规格维度，默认 0 |
| required_flag | tinyint | 是否必填，默认 0，对应领域字段 required |
| created_at / updated_at | bigint | 创建、更新时间 |
| version | int | 版本号，默认 0 |

唯一约束 `uk_attribute_category_name(category_id, name)`，其索引也支持按类目查询。

### product

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 商品主键 |
| name | varchar(128) | 商品名称，必填 |
| category_id | bigint | 所属类目 ID，必填 |
| status | varchar(16) | 商品状态，默认 DRAFT |
| attributes | text | 商品属性，拟按 JSON 对象存储 |
| created_at / updated_at | bigint | 创建、更新时间 |
| version | int | 版本号，默认 0 |

已有索引 `idx_product_category_status(category_id, status)`。当前表未记录卖家 ID，发布时的卖家资格校验仅能确认当前操作者身份。

### sku

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 规格主键，交易侧用作 skuId |
| product_id | bigint | 所属商品 ID，必填 |
| spec | varchar(128) | 规格描述 |
| price | bigint | 单价，单位为分，必填，取值由 `Price` 校验 |
| stock | int | 剩余件数，必填，取值由 `Stock` 校验 |
| status | tinyint | 规格启停状态，默认 1 |
| created_at / updated_at | bigint | 创建、更新时间 |
| version | int | 版本号，默认 0 |

已有索引 `idx_sku_product(product_id)`。

## 6. 时序

本节按 [DDD 与工程规范](../../course/lessons/05-DDD与规范.md) 和当前 Java 契约绘制。鉴权、Controller 和公开门面已接入。**读写门面内的编排、领域规则、仓储实现和用户服务适配均为评审方案**，实现进度见 §14。

| 图中参与者 | 职责与对象边界 |
|---|---|
| Controller → FacadeImpl | Controller 校验请求，转换 RequestVO 与 Request。FacadeImpl 实现 client 契约，分派读写并用 `ResponseUtil` 包装成功结果。Controller 将业务响应转换为 ResponseVO |
| CmdFacadeImpl / QueryFacadeImpl | 写门面编排多个聚合，写方法通过 `@Transactional` 管理本地事务。查询门面组装列表、树和分页。两者负责领域对象与契约对象的转换 |
| DomainFacade | 位于 application，每个领域门面只操作一个聚合，负责解包仓储的 Optional 并处理缺失。跨聚合写入由 CmdFacadeImpl 编排 |
| DomainService / 值对象 | domain 中的静态方法校验业务规则，`Price` 和 `Stock` 在构造时校验取值 |
| Repository / Ability | domain 定义接口。仓储实现通过 POConverter 和单表 Mapper 访问商品库，外部能力由 infrastructure-port 适配。图中仓储和能力的出站调用由实现类执行 |

### 鉴权与响应约定

`WebMvcConfig` 拦截 `/api/**` 与 `/internal/**`。OPTIONS 请求直接放行，其他请求共用下图。业务图从鉴权通过后开始，简写响应包装和异常传播。

```mermaid
sequenceDiagram
    actor C as 调用方
    participant M as Spring MVC
    participant I as TokenInterceptor
    participant P as TokenAbilityProvider
    participant T as TokenAbility<br/>JwtTokenAbilityImpl
    participant U as UserContextHolder
    C->>M: 访问商品或内部接口
    M->>I: preHandle
    break 缺少 Authorization 或未使用 Bearer
        I-->>M: 写入 401，返回 false
        M-->>C: HTTP 401
    end
    I->>P: getDefault()
    P-->>I: JWT 实现
    I->>T: parse(token)
    alt 凭证无效或过期
        T-->>I: 解析异常
        I-->>M: 写入 401，返回 false
        M-->>C: HTTP 401
    else 校验通过
        T-->>I: UserContext
        I->>U: set(context)
        I-->>M: 返回 true
        M->>M: 分派到 Controller，处理结果或异常
        M-->>C: ApiResponse
        M->>I: afterCompletion
        I->>U: clear()
    end
```

成功响应为 `ApiResponse<T>`，含 `code`、`message` 和 `data`，成功时 `code=0`。参数校验失败返回 HTTP 400。业务异常沿调用栈上抛，已开启的写事务回滚，`GlobalExceptionHandler` 按 §9 返回 HTTP 状态码和业务码，`data=null`。图中 `break` 表示本次请求到此结束。

### 6.1 新增类目

```mermaid
sequenceDiagram
    actor C as 运营
    participant H as CategoryController
    participant F as CategoryFacadeImpl
    participant A as Category<br/>CmdFacadeImpl
    participant D as Category<br/>DomainFacade
    participant S as Category<br/>DomainService
    participant R as CategoryRepository
    C->>H: POST /api/categories
    H->>F: createCategory(request)
    F->>A: createCategory(request)
    A->>A: 将请求转换为 Category
    A->>D: create(category)
    alt 顶级类目
        D->>D: 设置 parentId=0，level=1
    else 指定父类目
        D->>R: findById(parentId)
        R-->>D: 父节点或空
        break 父节点不存在
            D-->>A: 抛出 4001
        end
        D->>S: assertParentEnabled(parent)
        S-->>D: 通过，禁用时抛出 400
        D->>D: level = parent.level + 1
    end
    D->>R: existsSiblingName(parentId, name, null)
    R-->>D: nameExists
    D->>S: assertNameAvailable(nameExists)
    S-->>D: 通过，重名时抛出 4002
    D->>R: save(category)
    R-->>D: 已回填 ID 的 Category
    D-->>A: Category
    A-->>F: CategoryResponse
    F-->>H: ApiResponse
    H-->>C: CategoryResponseVO
```

### 6.2 修改类目

省略 `parentId` 时保留原父级，显式传 0 时移到根级。移动子树时拟按 §8.1 锁定受影响的节点并复核父链。该锁定策略仍待评审。

```mermaid
sequenceDiagram
    actor C as 运营
    participant H as CategoryController
    participant F as CategoryFacadeImpl
    participant A as Category<br/>CmdFacadeImpl
    participant D as Category<br/>DomainFacade
    participant S as Category<br/>DomainService
    participant R as CategoryRepository
    C->>H: PUT /api/categories/{id}
    H->>F: updateCategory(id, request)
    F->>A: updateCategory(id, request)
    rect rgb(233, 243, 255)
        Note over A,R: @Transactional，目标节点和后代一起更新
        A->>D: update(id, changes)
        D->>R: findById(id)
        R-->>D: 原节点或空
        break 目标类目不存在
            D-->>A: 抛出 4001
        end
        D->>D: 在副本上应用 changes<br/>得到最终父级与名称
        opt 父级发生变化
            D->>R: findAll()
            R-->>D: 类目节点列表
            D->>D: 建立 ID 索引<br/>定位受影响的子树
            opt 新父级非 0
                D->>S: assertParentEnabled(parent)
                S-->>D: 通过，禁用时抛出 400
                D->>S: assertNoCycle(id, parentId,<br/>categoriesById)
                S-->>D: 通过，成环时抛出 4003
            end
            D->>D: 计算新层级及后代层级差 delta
        end
        D->>R: existsSiblingName(parentId, name, id)
        R-->>D: nameExists，已排除自身
        D->>S: assertNameAvailable(nameExists)
        S-->>D: 通过，重名时抛出 4002
        D->>R: update(id, changes)，含重算的层级
        loop 每个需要调整层级的后代
            D->>R: update(childId, levelChange)
        end
        D-->>A: 更新完成
        A->>D: getById(id)
        D->>R: findById(id)
        R-->>D: 更新后的节点
        D-->>A: Category
    end
    A-->>F: CategoryResponse
    F-->>H: ApiResponse
    H-->>C: CategoryResponseVO
```

新父级或父链节点缺失时返回 `4001`，新父级禁用时返回 `400`。新增和修改均由唯一索引兜底，类目同级重名统一映射为 `4002`，见 §8.2。

### 6.3 查询类目树

```mermaid
sequenceDiagram
    actor C as 调用方
    participant H as CategoryController
    participant F as CategoryFacadeImpl
    participant Q as Category<br/>QueryFacadeImpl
    participant D as Category<br/>DomainFacade
    participant R as CategoryRepository
    C->>H: GET /api/categories/tree
    H->>F: categoryTree()
    F->>Q: categoryTree()
    Q->>D: findAll()
    D->>R: findAll()
    R-->>D: 按 sort、id 升序的节点
    D-->>Q: Category 列表
    Q->>Q: 第一遍转换为 CategoryResponse<br/>并按 ID 建索引
    Q->>Q: 第二遍按顺序加入根列表<br/>或父节点的 children
    Q-->>F: 根节点列表，无数据返回空列表
    F-->>H: ApiResponse
    H-->>C: CategoryResponseVO 树列表
```

### 6.4 新增属性模板

```mermaid
sequenceDiagram
    actor C as 运营
    participant H as AttributeTemplate<br/>Controller
    participant F as AttributeTemplate<br/>FacadeImpl
    participant A as AttributeTemplate<br/>CmdFacadeImpl
    participant K as Category<br/>DomainFacade
    participant D as AttributeTemplate<br/>DomainFacade
    participant S as AttributeTemplate<br/>DomainService
    participant R as AttributeTemplate<br/>Repository
    C->>H: POST /api/attribute-templates
    H->>F: createAttributeTemplate(request)
    F->>A: createAttributeTemplate(request)
    A->>K: getById(categoryId)
    break 类目不存在
        K-->>A: 抛出 4001
    end
    K-->>A: Category
    A->>A: 构建模板，保留 options、<br/>skuDimension 和 required
    A->>D: create(template)
    D->>R: existsByCategoryIdAndName<br/>(categoryId, name)
    R-->>D: nameExists
    D->>S: assertNameAvailable(nameExists)
    S-->>D: 通过，同类目重名时抛出 409
    D->>R: save(template)
    R-->>D: 已回填 ID 的模板
    D-->>A: AttributeTemplate
    A-->>F: AttributeTemplateResponse
    F-->>H: ApiResponse
    H-->>C: AttributeTemplateResponseVO
```

### 6.5 查询属性模板

```mermaid
sequenceDiagram
    actor C as 调用方
    participant H as AttributeTemplate<br/>Controller
    participant F as AttributeTemplate<br/>FacadeImpl
    participant Q as AttributeTemplate<br/>QueryFacadeImpl
    participant D as AttributeTemplate<br/>DomainFacade
    participant R as AttributeTemplate<br/>Repository
    C->>H: GET /api/attribute-templates
    H->>F: listAttributeTemplates(categoryId)
    F->>Q: listAttributeTemplates(categoryId)
    Q->>D: list(categoryId)
    alt 已传 categoryId
        D->>R: listByCategoryId(categoryId)
    else 省略 categoryId
        D->>R: findAll()
    end
    R-->>D: 模板列表或空列表
    D-->>Q: AttributeTemplate 列表
    Q-->>F: AttributeTemplateResponse 列表
    F-->>H: ApiResponse
    H-->>C: 模板列表，含选项、规格维度和必填标记
```

### 6.6 发布商品

卖家身份通过后才开始本地写事务。发布校验、SPU 和全部 SKU 写入处于同一个事务中，任一规格写入失败都会回滚整次发布。

```mermaid
sequenceDiagram
    actor C as 卖家调用方
    participant H as ProductController
    participant F as ProductFacadeImpl
    participant A as ProductCmdFacadeImpl
    participant U as UserAbility/UserProxy/SellerFacade
    participant UserSvc as user-service(8081)
    participant K as CategoryDomainFacade
    participant T as AttributeTemplateDomainFacade
    participant D as ProductDomainService/DomainFacade
    participant R as ProductRepository
    participant M as ProductMapper/SkuMapper
    C->>H: POST /api/products（带 Bearer Token）
    H->>F: createProduct(Request)
    F->>A: checkSeller(accountId)
    A->>A: UserContextHolder 读取角色与 accountId
    break 当前角色不是卖家
        A-->>F: 拒绝发布（HTTP 403）
        F-->>H: 返回错误
        H-->>C: HTTP 403
    end
    A->>U: isSellerEnabled(accountId)
    Note over U,UserSvc: 本地写事务外，Nacos 服务发现，RequestInterceptor 透传 Token
    U->>UserSvc: GET /api/sellers/account/{accountId}<br/>SellerFacade.detailByAccountId
    UserSvc-->>U: 卖家详情或 404/鉴权错误
    U->>U: 核对卖家存在、accountId 归属及启用状态
    alt 卖家不存在、归属不符或已禁用
        U-->>A: false
        A-->>F: 拒绝发布（HTTP 403），不启动写事务
        F-->>H: 返回错误
        H-->>C: HTTP 403
    else Token 失效或用户服务调用失败
        U-->>A: 传播鉴权错误或远程调用异常
        A-->>F: 终止发布，不启动写事务
        F-->>H: 返回错误
        H-->>C: HTTP 401 或服务调用错误
    else 卖家存在且已启用
        U-->>A: true
        A-->>F: 校验通过
        F->>A: createProduct(Request)
        rect rgb(233, 243, 255)
            Note over A,M: @Transactional，仅访问商品库
            A->>K: getById(categoryId)
            K-->>A: Category 或缺失异常 4001
            A->>T: list(categoryId)
            T-->>A: 当前属性模板列表
            loop 每个 SkuRequest
                A->>A: 用 Price.of 和 Stock.of 构造 SKU
            end
            A->>A: 组装 DRAFT 商品及全部 SKU
            A->>D: validateForPublish(product, category, templates)
            alt 类目已禁用、必填属性缺失或 SKU 不合法
                D-->>A: 抛出对应业务异常（400 或 4004）
                A-->>F: 事务回滚，发布失败
                F-->>H: 返回错误
                H-->>C: 发布失败
            else 校验通过
                D-->>A: 校验通过
                A->>D: create(product)
                D->>R: save(product)
                R->>M: insert(productPO)
                M-->>R: 回填 productId
                loop 每个 SKU
                    R->>M: insert(skuPO，关联 productId)
                    M-->>R: 回填 skuId
                end
                alt 任一 SPU 或 SKU 写入失败
                    R-->>D: 写入异常
                    D-->>A: 向上抛出异常
                    A-->>F: 回滚 SPU 和全部 SKU
                    F-->>H: 返回错误
                    H-->>C: 发布失败
                else 全部写入成功
                    R-->>D: 返回已回填 ID 的商品聚合
                    D-->>A: Product
                    A-->>F: ProductResponse（含商品及 SKU ID）
                    F-->>H: ApiResponse
                    H-->>C: 发布成功（DRAFT，含 id）
                end
            end
        end
    end
```

### 6.7 商品详情

```mermaid
sequenceDiagram
    actor C as 调用方
    participant H as ProductController
    participant F as ProductFacadeImpl
    participant Q as Product<br/>QueryFacadeImpl
    participant D as Product<br/>DomainFacade
    participant R as ProductRepository
    C->>H: GET /api/products/{id}
    H->>F: detail(id)
    F->>Q: detail(id)
    Q->>D: getById(id)
    D->>R: findById(id)
    R-->>D: Optional 包装的商品聚合
    break 商品不存在
        D-->>Q: 抛出 4101
    end
    D-->>Q: Product，含全部 SKU
    Q-->>F: ProductResponse<br/>含 attributes 和 SkuDTO 列表
    F-->>H: ApiResponse
    H-->>C: ProductResponseVO
```

### 6.8 商品分页

```mermaid
sequenceDiagram
    actor C as 调用方
    participant H as ProductController
    participant F as ProductFacadeImpl
    participant Q as Product<br/>QueryFacadeImpl
    participant D as Product<br/>DomainFacade
    participant R as ProductRepository
    participant M as ProductMapper<br/>SkuMapper
    C->>H: GET /api/products/page
    H->>F: page(page, size, keyword,<br/>status, categoryId)
    F->>Q: page(page, size, keyword,<br/>status, categoryId)
    opt 指定商品状态
        Q->>Q: ProductStatusEnum.from(status)<br/>非法值抛出 400
    end
    Q->>D: page(page, size, keyword,<br/>statusEnum, categoryId)
    D->>R: page(page, size, keyword,<br/>statusEnum, categoryId)
    R->>M: ProductMapper.selectPage<br/>按筛选条件分页
    M-->>R: 当页商品和匹配总数
    opt 当页有商品
        R->>M: SkuMapper.selectList<br/>按当页商品 ID 批量查询
        M-->>R: 规格列表
        R->>R: 按 productId 分组<br/>回填 SKU
    end
    R-->>D: 商品聚合分页
    D-->>Q: PageResult<br/>空页保留匹配总数
    Q-->>F: ProductResponse 分页<br/>保留 total、page、size
    F-->>H: ApiResponse
    H-->>C: 商品分页及各商品的 SKU
```

### 6.9 商品上架

```mermaid
sequenceDiagram
    actor C as 卖家
    participant H as ProductController
    participant F as ProductFacadeImpl
    participant A as Product<br/>CmdFacadeImpl
    participant U as UserAbility/UserProxy/SellerFacade
    participant UserSvc as user-service(8081)
    participant D as Product<br/>DomainFacade
    participant R as ProductRepository
    participant K as Category<br/>DomainFacade
    participant T as AttributeTemplate<br/>DomainFacade
    participant V as Product<br/>DomainService
    C->>H: PUT /api/products/{id}/on
    H->>F: onShelf(id)
    F->>A: checkSeller(accountId)
    A->>A: UserContextHolder 读取角色与 accountId
    break 当前角色不是卖家
        A-->>F: 拒绝上架（HTTP 403）
        F-->>H: 返回错误
        H-->>C: HTTP 403
    end
    A->>U: isSellerEnabled(accountId)
    Note over U,UserSvc: 本地写事务外，Nacos 服务发现，RequestInterceptor 透传 Token
    U->>UserSvc: GET /api/sellers/account/{accountId}<br/>SellerFacade.detailByAccountId
    UserSvc-->>U: 卖家详情或 404/鉴权错误
    U->>U: 核对卖家存在、accountId 归属及启用状态
    alt 卖家不存在、归属不符或已禁用
        U-->>A: false
        A-->>F: 拒绝上架（HTTP 403），不启动写事务
        F-->>H: 返回错误
        H-->>C: HTTP 403
    else Token 失效或用户服务调用失败
        U-->>A: 传播鉴权错误或远程调用异常
        A-->>F: 终止上架，不启动写事务
        F-->>H: 返回错误
        H-->>C: HTTP 401 或服务调用错误
    else 卖家存在且已启用
        U-->>A: true
        A-->>F: 校验通过
        F->>A: onShelf(id)
        rect rgb(233, 243, 255)
            Note over A,V: @Transactional，按上架时的类目、模板和规格复检
            A->>D: getById(id)
            D->>R: findById(id)
            R-->>D: 商品聚合或空
            D-->>A: Product，缺失时抛出 4101
            A->>K: getById(product.categoryId)
            K-->>A: Category，缺失时抛出 4001
            A->>T: list(product.categoryId)
            T-->>A: 最新模板列表
            A->>V: validateForOnShelf(product, category, templates)
            break 类目禁用、缺必填属性或没有启用且库存非负的 SKU
                V-->>A: 缺必填属性抛出 4004，其他校验失败抛出 400，保留原状态
            end
            A->>D: updateStatus(id, ON)
            D->>R: updateStatus(id, ON)
            R-->>D: 状态更新完成
            D-->>A: 完成
            A-->>F: 提交成功
            F-->>H: ApiResponse
            H-->>C: code=0，data=null
        end
    end
```

### 6.10 商品下架

```mermaid
sequenceDiagram
    actor C as 卖家
    participant H as ProductController
    participant F as ProductFacadeImpl
    participant A as Product<br/>CmdFacadeImpl
    participant U as UserAbility/UserProxy/SellerFacade
    participant UserSvc as user-service(8081)
    participant D as Product<br/>DomainFacade
    participant R as ProductRepository
    C->>H: PUT /api/products/{id}/off
    H->>F: offShelf(id)
    F->>A: checkSeller(accountId)
    A->>A: UserContextHolder 读取角色与 accountId
    break 当前角色不是卖家
        A-->>F: 拒绝下架（HTTP 403）
        F-->>H: 返回错误
        H-->>C: HTTP 403
    end
    A->>U: isSellerEnabled(accountId)
    Note over U,UserSvc: 本地写事务外，Nacos 服务发现，RequestInterceptor 透传 Token
    U->>UserSvc: GET /api/sellers/account/{accountId}<br/>SellerFacade.detailByAccountId
    UserSvc-->>U: 卖家详情或 404/鉴权错误
    U->>U: 核对卖家存在、accountId 归属及启用状态
    alt 卖家不存在、归属不符或已禁用
        U-->>A: false
        A-->>F: 拒绝下架（HTTP 403），不启动写事务
        F-->>H: 返回错误
        H-->>C: HTTP 403
    else Token 失效或用户服务调用失败
        U-->>A: 传播鉴权错误或远程调用异常
        A-->>F: 终止下架，不启动写事务
        F-->>H: 返回错误
        H-->>C: HTTP 401 或服务调用错误
    else 卖家存在且已启用
        U-->>A: true
        A-->>F: 校验通过
        F->>A: offShelf(id)
        rect rgb(233, 243, 255)
            Note over A,R: @Transactional，校验商品并更新下架状态
            A->>D: getById(id)
            D->>R: findById(id)
            R-->>D: 商品聚合或空
            break 商品不存在
                D-->>A: 抛出 4101
            end
            D-->>A: Product
            A->>D: updateStatus(id, OFF)
            D->>R: updateStatus(id, OFF)
            R-->>D: 更新商品状态及审计字段<br/>SKU 状态不变
            D-->>A: 完成
            A-->>F: 提交成功
            F-->>H: ApiResponse
            H-->>C: code=0，data=null
        end
    end
```

### 6.11 内部 SKU 查询

交易接口由 `SkuController` 接收，继续走商品门面。`Sku` 是 `Product` 聚合内的实体，领域门面从所属商品中取出目标规格。

```mermaid
sequenceDiagram
    actor C as 交易服务
    participant H as SkuController
    participant F as ProductFacadeImpl
    participant Q as Product<br/>QueryFacadeImpl
    participant D as Product<br/>DomainFacade
    participant R as ProductRepository
    C->>H: GET /internal/skus/{skuId}
    H->>F: getSku(skuId)
    F->>Q: getSku(skuId)
    Q->>D: getSku(skuId)
    D->>R: findBySkuId(skuId)
    R-->>D: 所属商品聚合或空
    break 找不到目标规格
        D-->>Q: 抛出 4201
    end
    D-->>Q: 目标 Sku
    Q-->>F: SkuResponse<br/>单价为分，库存为件
    F-->>H: ApiResponse
    H-->>C: SkuResponseVO<br/>status 表示 SKU 启停
```

### 6.12 内部扣库存

先区分规格是否存在，再根据条件更新的影响行数判定扣减结果。查到的库存只代表读取时的余量。§8.5 的商品行锁方案仍待评审，图中单独标出。

```mermaid
sequenceDiagram
    actor C as 交易服务
    participant H as SkuController
    participant F as ProductFacadeImpl
    participant A as Product<br/>CmdFacadeImpl
    participant D as Product<br/>DomainFacade
    participant S as Product<br/>DomainService
    participant R as ProductRepository
    participant M as SkuMapper
    C->>H: POST /internal/skus/{skuId}/deduct
    break quantity 为空或小于 1
        H-->>C: 参数校验失败，HTTP 400
    end
    H->>F: deductStock(skuId, request)
    F->>A: deductStock(skuId, request)
    rect rgb(233, 243, 255)
        Note over A,M: @Transactional，仅覆盖商品库内的校验与扣减
        A->>D: deductStock(skuId, quantity)
        D->>S: validateDeductQuantity(quantity)
        S-->>D: 通过，非法时抛出 400
        D->>R: findBySkuId(skuId)
        R-->>D: 商品聚合或空
        break 规格不存在
            D-->>A: 抛出 4201<br/>事务回滚，HTTP 404
        end
        D->>R: deductStock(skuId, quantity)
        opt 待评审，扣减时复核商品状态
            Note over R: 通过 ProductMapper<br/>锁定并读取商品状态
            break 商品未上架
                R-->>D: false
                D-->>A: 抛出 4202<br/>事务回滚，HTTP 409
            end
        end
        R->>M: 按 skuId 扣减 quantity<br/>status=1 且 stock ≥ quantity
        M-->>R: 影响行数
        alt 影响 0 行
            R-->>D: false
            D-->>A: 抛出 4202<br/>事务回滚，HTTP 409
        else 影响 1 行
            R-->>D: true
            D-->>A: 扣减成功（void）
        end
    end
    opt 事务提交成功
        A-->>F: true
        F-->>H: ApiResponse
        H-->>C: code=0，data=true
    end
```

## 7. 接口设计

下表按 [CategoryFacade](../product-service-client/src/main/java/com/xingyun/training/product/client/facade/CategoryFacade.java)、[AttributeTemplateFacade](../product-service-client/src/main/java/com/xingyun/training/product/client/facade/AttributeTemplateFacade.java) 和 [ProductFacade](../product-service-client/src/main/java/com/xingyun/training/product/client/facade/ProductFacade.java) 列出现有 HTTP 方法、路径和主要参数。所有接口均需登录，响应列展示成功时的 `data`。

### 类目与属性模板

| 方法 | 路径 | 主要参数 | 返回 | 时序 |
|---|---|---|---|---|
| POST | `/api/categories` | parentId、name、sort、status | CategoryResponse | §6.1 |
| PUT | `/api/categories/{id}` | 可选 parentId、name、sort、status | CategoryResponse | §6.2 |
| GET | `/api/categories/tree` | 无 | CategoryResponse 树列表 | §6.3 |
| POST | `/api/attribute-templates` | categoryId、name、options、skuDimension、required | AttributeTemplateResponse | §6.4 |
| GET | `/api/attribute-templates` | 可选 categoryId | AttributeTemplateResponse 列表 | §6.5 |

### 商品

| 方法 | 路径 | 主要参数 | 返回 | 时序 |
|---|---|---|---|---|
| POST | `/api/products` | name、categoryId、attributes、skus | ProductResponse | §6.6 |
| GET | `/api/products/{id}` | 商品 ID | ProductResponse | §6.7 |
| GET | `/api/products/page` | page 默认 1，size 默认 10，可选 keyword、status、categoryId | PageResult&lt;ProductResponse&gt; | §6.8 |
| PUT | `/api/products/{id}/on` | 商品 ID | null | §6.9 |
| PUT | `/api/products/{id}/off` | 商品 ID | null | §6.10 |

发布示例对应 PRD 主流程第 3 项。假设 T 恤类目 ID 为 3，颜色和尺码为必填属性。

```json
{
  "name": "纯棉短袖 T 恤",
  "categoryId": 3,
  "attributes": {"颜色": "白色、黑色", "尺码": "M、L", "面料": "纯棉"},
  "skus": [
    {"spec": "白色 M 码", "price": 9900, "stock": 1},
    {"spec": "黑色 L 码", "price": 9900, "stock": 10}
  ]
}
```

### 交易侧内部接口

| 方法 | 路径 | 主要参数 | 返回 | 时序 |
|---|---|---|---|---|
| GET | `/internal/skus/{skuId}` | 规格 ID | SkuResponse | §6.11 |
| POST | `/internal/skus/{skuId}/deduct` | 规格 ID，正文 `{"quantity":1}` | true | §6.12 |

`SkuResponse` 固定字段为 `id: Long`、`productId: Long`、`spec: String`、`price: Long`、`stock: Integer`、`status: Integer`。交易侧使用实时单价计价。扣减失败通过 HTTP 状态码和业务码表达。现有扣减请求只有数量，调用方遇到超时应先核实结果，避免自动重试导致重复扣减。

## 8. 关键方案

### 8.1 类目树与防成环

1. 仓储一次查询全部类目，按 `sort ASC, id ASC` 排序。同级排序值相同则按主键稳定展示。
2. 第一遍遍历建立 `Map<Long, CategoryResponse>`。第二遍将顶级节点加入根列表，其余节点按 `parentId` 挂到父节点的 `children`。即使父级排在子级之后也能关联。内存组装时间和空间均为 O(N)，数据库排序耗时另计。
3. 调整 A 的父级为 P 时，从 P 沿 `parentId` 向上走到 0。遇到 A 或 `visited.add(id)` 返回 false，抛出 `CATEGORY_CYCLE`。缺少引用节点时报 `CATEGORY_NOT_FOUND`。例如将“服装”移到“T 恤”下，路径为 T 恤 → 上衣 → 服装，命中目标后拒绝保存。
4. 移动子树时计算 `delta = 新层级 - 原层级`，对全部后代同步加上 delta。拟在同一事务内按 ID 顺序锁定本次调整涉及的节点，再按锁定后的关系复核父链并更新，覆盖两个请求同时将 A 和 B 互设为父级的情况。

### 8.2 唯一性与字段转换

- 类目查重使用最终的 `(parent_id, name)`，修改时排除自身。模板按 `(category_id, name)` 查重。初始化脚本已定义两组唯一约束，根节点用 0 表示。已有库应用约束前需检查空父级和重复记录。
- 重名预检可给出具体提示。并发插入触发唯一约束时，类目重名按 `4002` 处理，模板重名按 `409` 处理。现有通用 `DuplicateKeyException` 处理器统一返回 409，类目重名需要在仓储中识别对应约束。
- MapStruct 转换器用静态 `INSTANCE`。持久化时分别读取 `Price.getCents()`、`Stock.getQuantity()`，回读时通过 `Price.of`、`Stock.of` 构造。模板选项和商品属性由 POConverter 负责 JSON 往返转换。
- `SkuRequestVO.price`、`SkuRequest.price` 和 `Price.of` 的最低价格均为 1 分。HTTP 入口还要验证小数输入，例如 `99.5` 应返回 400。若 JSON 绑定阶段已把小数截断成整数，值对象无法恢复原始输入，需在反序列化阶段拦截。

### 8.3 卖家身份与跨服务调用

发布、上架和下架前都从 `UserContextHolder` 读取账号和角色，非卖家拒绝操作。应用编排通过 `UserAbilityProvider` 获取领域层定义的 `UserAbility`，调用 `isSellerEnabled(accountId)` 检查卖家。`UserAbilityImpl` 调用 `UserProxy` 查询卖家。代理复用 `user-service-client` 提供的 `SellerFacade.detailByAccountId` 发起 Feign 请求，解包响应并转为 `SellerInfo`。`UserAbilityImpl` 核对返回的 `accountId` 与登录账号一致且卖家状态为启用，不额外校验账号本身的启用状态。Feign 使用 Nacos 发现 `user-service`，由该客户端的 `RequestInterceptor` 透传当前请求的 Authorization。

**账号映射**　商品服务通过 [UserProxy.querySellerByAccountId](../product-service-infrastructure-port/src/main/java/com/xingyun/training/product/infrastructure/port/rpc/user/UserProxy.java) 调用 `SellerFacade.detailByAccountId`，由用户服务按 `seller.account_id` 查找资料。`accountId` 与独立自增的 `seller.id` 是不同字段，调用方校验返回的 `accountId` 与登录账号一致，并核对卖家启用状态。

卖家缺失、归属不符或已禁用时拒绝当前商品操作并返回 403。凭证失效返回 401。远程超时或无可用实例时终止当前操作并记录调用失败，按现有系统异常路径处理。日志避免记录完整 Token。

### 8.4 发布事务与上下架

- 发布、上架和下架都先在商品写事务外完成卖家 Feign 校验，再通过 Spring 代理进入 `ProductCmdFacadeImpl` 的 `@Transactional` 写方法。等待用户服务时不占用商品写事务，避免同类自调用使事务失效。
- 事务内读取类目与模板，逐个检查必填属性和 SKU。`ProductRepository.save` 负责新增完整商品聚合，先插入商品并回填 ID，再写入全部 SKU 并回填 SKU ID。任一写入失败，整个事务回滚。`ProductRepository.findBySkuId` 按规格主键加载所属商品聚合，由商品领域门面取出目标规格。`ProductRepository.deductStock` 提供条件扣减。
- 上架时重新加载当前数据，复检通过后仅修改状态、更新时间等必要字段。下架只更新商品状态。交易侧已生成的订单使用其自身保存的快照。

### 8.5 条件扣减与可售状态

查询 SKU 用于区分“规格不存在”和“存在但扣减失败”。扣减成败以同一条 SQL 的影响行数为准。两个事务可能都读到库存 1，若都无条件减 1，最终库存会变为 -1。

```sql
UPDATE sku
SET stock = stock - #{quantity},
    updated_at = #{now}
WHERE id = #{skuId}
  AND status = 1
  AND stock >= #{quantity}
```

本地事务先校验数量并检查 SKU 存在性。仓储用 MyBatis-Plus 条件更新表达上述 SQL，按影响行数返回布尔值。第一笔扣完最后 1 件后，下一笔更新时库存条件失效，影响 0 行。应用层将其转为 `STOCK_NOT_ENOUGH`。禁用规格同样返回 4202。

**商品状态与规格状态**　上述 SQL 只检查 SKU。下架仅把 `product.status` 改为 OFF，SKU 可能仍为启用。为满足下架后停止新购的要求，拟在扣减事务内先按 SKU 的 `productId` 锁定并读取商品行，确认状态为 ON 后再执行条件更新。下架更新同一商品行，按事务先后决定结果。该方案会让同一商品下不同 SKU 的扣减等待商品行锁，需在 S2 确认可售口径与并发代价。

### 8.6 分页与规格回填

商品名称按关键词模糊匹配，状态按枚举精确查询。`ProductFacade.page` 将可选 `categoryId` 传给商品查询门面。分页和总数共用过滤条件，拟按 `id DESC` 稳定排序。`ProductRepository.page` 先查当页商品，再按商品 ID 批量加载 SKU 并回填。详情由 `ProductRepository.findById` 返回含全部规格的商品聚合。无匹配时返回 `list=[]`、`total=0`。翻页越界时保留实际匹配总数。

## 9. 错误码

业务码取自 [ProductServiceErrorCode](../product-service-common/src/main/java/com/xingyun/training/product/common/exception/ProductServiceErrorCode.java)。HTTP 列依据现有 [GlobalExceptionHandler](../product-service-application/src/main/java/com/xingyun/training/product/application/config/GlobalExceptionHandler.java) 和鉴权拦截器。具体触发场景按本方案设计，待业务实现后验证。

| code | 枚举 | HTTP | 说明 |
|---|---|---|---|
| 0 | SUCCESS | 200 | 操作成功 |
| 400 | PARAM_ERROR | 400 | 价格、库存、扣减数量或启停状态非法，发布缺少规格，目标类目或父类目已禁用，上架时无可用规格 |
| 401 | UNAUTHORIZED | 401 | 未登录、凭证无效或过期 |
| 403 | FORBIDDEN | 403 | 当前账号无有效卖家资格或卖家禁用 |
| 404 | NOT_FOUND | 404 | 通用资源不存在 |
| 409 | CONFLICT | 409 | 同类目属性名重复等数据冲突 |
| 500 | INTERNAL_ERROR | 500 | 未预期系统异常 |
| 4001 | CATEGORY_NOT_FOUND | 404 | 目标类目或指定的父类目不存在 |
| 4002 | CATEGORY_NAME_EXISTS | 409 | 同一父级下类目重名 |
| 4003 | CATEGORY_CYCLE | 400 | 将类目挂到自身或后代下，或父链存在环 |
| 4004 | ATTRIBUTE_REQUIRED | 400 | 必填属性缺失或值为空白 |
| 4101 | PRODUCT_NOT_FOUND | 404 | 商品不存在 |
| 4201 | SKU_NOT_FOUND | 404 | 目标规格不存在 |
| 4202 | STOCK_NOT_ENOUGH | 409 | 库存不足或规格不可售 |

## 10. 测试

### 10.1 主流程验收

按 [PRD 第六节](PRD.md) 的顺序准备数据。下表是验收计划，执行时同时核对接口返回和数据库状态。

| PRD 用例 | 操作 | 关键断言 |
|---|---|---|
| 主流程 1 | 新增服装、上衣、T 恤，再查树 | 根的 parentId 为 0，层级依次 1、2、3，同级按 sort 排序 |
| 主流程 2 | 在 T 恤下添加颜色、尺码、面料 | 按类目查得 3 项。颜色和尺码为必填规格维度，面料可选 |
| 主流程 3 | 启用卖家按 §7 示例发布 | 返回 DRAFT，落库 1 个 SPU、2 个 SKU，均为 9900 分，库存分别为 1 和 10 |
| 主流程 4 | 上架后查详情和分页 | 两处均为 ON，均包含两个 SKU。验证关键词、状态、类目及无匹配结果 |
| 主流程 5 | 交易侧查白色 M 码并扣 1 件 | 单价为 9900 分，扣减返回 true，再查库存为 0，另一规格仍为 10 |
| 主流程 6 | 下架并按 OFF 查询 | 下架商品可查，ON 列表排除该商品。W3 联调核对下架前订单快照 |

### 10.2 异常与并发验收

| PRD 用例 | 操作 | 关键断言 |
|---|---|---|
| 异常 1 | 访问类目、商品和内部接口，分别缺少或使用过期凭证 | HTTP 401，业务写入次数为 0 |
| 异常 2 | 使用禁用卖家、非卖家或账号不匹配的卖家资料发布 | HTTP 403，商品和规格均未落库。另以账号 ID 与卖家 ID 不同的合法卖家验证成功路径 |
| 异常 3 | 将服装的父级改为自身或 T 恤 | 4003，原父级及全部后代层级保持原值 |
| 异常 4 | 同父级下重复类目名、同类目下重复属性名 | 分别返回 4002 和 409。只改排序且保留原名应成功 |
| 异常 5 | 省略颜色或填空白，提交小数价、零价、负库存或空规格列表 | 缺属性返回 4004，其他非法入参返回 400，SPU 和 SKU 表均无新增 |
| 异常 6 | 禁用全部 SKU 后上架，或扣减不存在的 SKU | 上架失败并保持 DRAFT。扣减不存在规格返回 HTTP 404、4201 |
| 并发 7 | 10 个线程同时对库存为 1 的启用规格各扣 1 件 | 成功 1 次，4202 恰好 9 次，其他异常 0 次，最终库存 0 |

并发测试使用 `@SpringBootTest` 和真实 H2。先提交已上架商品与库存 1 的规格，再用 10 个工作线程和 `CountDownLatch` 同步起跑。每个线程独立调用写入口，在 `finally` 里报告完成。主线程限时等待，核对所有任务结果并重新查库。联调时在 MySQL 复测竞争写入与下架并发场景。

### 10.3 分层测试与执行

- 值对象及枚举按边界值断言。现有值对象测试覆盖 1 分、零库存、空值、零价及负数；商品聚合测试验证 SKU 持有价格与库存。
- Converter 使用静态实例，覆盖空值、字段映射、属性与选项的 JSON 往返。DomainService 覆盖成环、必填属性、上架复检和零库存边界。
- CmdFacade 用 Mockito 验证失败路径无写入。仓储与集成测试覆盖重复键、分页批量回填、第二条 SKU 写入失败后整单回滚及条件扣减。
- 初期目标为行覆盖率 ≥ 70%、分支覆盖率 ≥ 50%，结业目标分别为 80% 与 60%。从仓库根目录执行以下命令，首条用于准备本地用户服务依赖。

```powershell
mvn -f user-service/pom.xml -pl user-service-client -am -DskipTests install
mvn -f product-service/pom.xml clean test
```

## 11. 发布与回滚

- **本地验证**　商品服务监听 8082，`product-service-server/pom.xml` 已启用 `spring-boot-maven-plugin` 支持 `java -jar` 启动。`application.yml` 默认 `spring.profiles.default: w2`，使用内存 H2（`mall_product`）并按 `application-w2.yml` 注册到内网 Nacos（`10.21.221.128:8848`，namespace `220250946451`）；离线单元测试通过 `src/test/resources/config/application-w2.properties` 关闭 Nacos 注册发现，无 Nacos 独立启动可传 `--spring.cloud.nacos.discovery.enabled=false`。检查 `/actuator/health` 和 `/swagger-ui.html`。
- **联调准备**　内网 Nacos + H2 联调直接使用默认 `w2` 配置即可；如需本地 Nacos（`127.0.0.1:8848`）或 MySQL，可分别启用 `nacos`（`application-nacos.yml`）与 `mysql` 配置并预先准备 `mall_product`。确认用户服务 8081 与商品服务 8082 在 Nacos 可被发现且已接入 Feign 客户端扫描与 Token 透传后，执行登录、卖家查询、发布、上架和扣减。
- **数据变更**　当前 `schema.sql` 包含删表重建语句，仅用于可重建的测试库。MySQL 配置已关闭自动初始化。持久库先备份并检查重复数据，再单独执行增量建表或索引变更。
- **回滚**　恢复上一可用应用版本及对应配置，保留兼容字段与业务记录。对照发布前后的库存与交易记录核实已提交扣减，避免回滚代码时覆盖真实库存变化。

## 12. 工作量

以下按 PRD 排期估算开发投入，部分工作可在评审期间交叉进行。

| 项 | 人日 |
|---|---:|
| 需求核对、领域模型和契约评审 | 1 |
| 类目树、调整父级及属性模板 | 1 |
| 卖家联调、发布、商品查询和上下架 | 1.5 |
| 内部规格查询与条件扣减 | 0.5 |
| 分层测试、并发验证、文档与演示 | 1 |
| 合计 | 5 |

12 月 14 日对齐需求，12 月 16 日评审技术方案和用例，12 月 18 日演示核心链路及并发结果，12 月 20 日前完成提测与合入准备。

## 13. 代码结构

以下为当前七模块结构，括号内标注后续落点。

    product-service
    ├── product-service-client               facade、domain/request、domain/response
    ├── product-service-common               domain/constants、domain/dto、domain/response、enums、exception、util
    ├── product-service-domain               aggregate/{category,attribute,product}、service、ability/{token,user}
    ├── product-service-application          controller、domain、converter、facade/{impl,cmd,query,domain}、ability、config
    ├── product-service-infrastructure       四组 PO 和 Mapper、MyBatis-Plus 分页配置
    ├── product-service-infrastructure-port  JwtTokenAbilityImpl（待补用户服务适配及 Feign 请求拦截器）
    └── product-service-server               启动类、application*.yml、schema.sql

类目、属性模板、商品各有一个聚合仓储接口。SKU 是商品聚合内实体，单表访问由 SkuMapper 承担。静态 DomainService 已声明规则签名，方法体为待实现占位。POConverter、RepositoryImpl 和 Feign 适配进入第 7–8 步。

## 14. 第二周作业边界

**已具备**　12 条路由、HTTP VO 与 Client 对象转换、三组 CmdFacade / QueryFacade / DomainFacade 接口、JWT 鉴权与异常处理、三组聚合仓储接口、四组 PO 与 Mapper。读写门面实现保留占位，业务验收、跨服务调用与十线程并发验证仍待实施。

**Java 调用方适配**　类目和属性模板方法分别迁至 CategoryFacade 与 AttributeTemplateFacade。商品分页在末尾增加 categoryId，省略筛选时 Java 调用方传 null。商品详情的规格列表使用 SkuDTO，交易查询继续返回 SkuResponse。HTTP 路径和规格字段保持兼容。

**S2 评审待确认项**

| 事项 | 当前约束或差异 | 需要确认的决定 |
|---|---|---|
| 卖家 ID | 登录返回的 userId 与 accountId 相同，卖家详情按 sellerId 查找 | 按 §8.3 明确由用户服务提供的账号与卖家映射，使用不同 ID 的测试数据联调 |
| 交易可售状态 | `SkuResponse.status` 仅表示 SKU 启停，交易还需确认 SPU 已上架 | 确认交易侧是否通过 productId 另查商品详情，以及是否采用 §8.5 的商品状态复核方案 |

**S3 验收路径**　登录 → 建三级类目 → 配置属性模板 → 发布双规格商品 → 上架 → 查详情及分页 → 查询 SKU → 扣减成功及不足拦截 → 下架。另用独立数据演示 10 线程抢 1 件，并在 W3 接入前核对两个内部接口的路径、字段、状态口径和错误码。
