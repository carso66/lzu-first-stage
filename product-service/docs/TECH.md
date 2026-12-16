# 【技术方案】第一阶段训练 商品服务 V1.0

## 文档变更日志

| 日期 | 版本 | 改动人 | 内容 |
|---|---|---|---|
| 2026-12-14 | 1.0.0 | 训练项目组 | 初始化（S1 需求评审后立项） |
| 2026-12-15 | 1.0.1 | 训练项目组 | 方案内审：属性与类目由「属性挂在类目下」修正为「属性池 + 类目侧关系实体」 |
| 2026-12-15 | 1.0.2 | 训练项目组 | 二轮评审：时序补齐 Facade 层、控制器收敛为 3 个、解绑改为 update 批量、查询统一 POST JSON |
| 2026-12-15 | 1.0.3 | 训练项目组 | 三轮评审：取消 PUT，14 个接口全部 POST；路径动词化，路径变量收进 body |
| 2026-12-16 | 1.0.4 | 训练项目组 | 登录上下文字段语义修正：`userId` 更名为 `identityId`（卖家 id / 买家 id，由 `role` 区分）；发布商品补「仅 SELLER 身份可发布」校验（非卖家 4301），再做卖家启用校验 |
| 2026-12-16 | 1.0.5 | 训练项目组 | 身份类型改为枚举判定：product-common 定义 `UserTypeEnum` 镜像 user-service-common 的同名枚举，`LoginUser.role` 持枚举，发布校验比较 `UserTypeEnum.SELLER`，移除硬编码字符串 |

## 1. 术语

| 术语 | 说明 |
|---|---|
| Category | 类目聚合根，多叉树节点，承载层级/排序/启停 |
| CategoryAttribute | 类目聚合内的**关系实体**：表示「某类目使用某属性」，必填性与排序挂在这里 |
| AttributeTemplate | 属性聚合根，属性池中的一条属性定义（属性名/可选值/是否规格维度） |
| Product | 商品聚合根（SPU），承载名称、类目、属性值、售卖状态与 SKU 列表 |
| Sku | 商品聚合内实体，最小可售卖单元，持有价格与库存值对象 |
| Price | 价格值对象，`Long` 分，非正数非法 |
| Stock | 库存值对象，非负，扣减返回新值对象 |

## 2. 需求与范围

- 类目：新增、修改（含改父级防成环）、树查询、**批量关联/解绑属性**（一次 update 全量覆盖）。
- 属性：属性池新增、属性池列表（支持关键字）。
- 商品：发布（SPU + 至少 1 个 SKU）、详情、分页、上架、下架。
 - 身份约束：一个账号只有一个身份（`BUYER` 或 `SELLER`），Token 中 `identityId` 为该身份的 id（买家 id 或卖家 id），不是账号 id；商品发布仅允许 `SELLER` 身份。
- 交易支撑（供 W3 支付域）：内部 SKU 查询、内部库存扣减（条件更新防超卖）。
- 鉴权：除健康检查与 Swagger 外，`/api/**` 与 `/internal/**` 全部校验 Bearer Token。
- **不做**：品牌管理、营销促销价/优惠券、多仓库存中心、SKU 组合矩阵自动生成、图片/富文本存储、分布式事务、Redis 分布式锁。

## 3. 用例

| 角色 | 用例 |
|---|---|
| 运营 | 建三级类目树、改类目、给类目批量挂载/解绑属性（区分必填） |
| 运营 | 在属性池建属性，供多个类目复用 |
| 卖家 | 发布商品、查看详情/分页、上架、下架 |
| 交易侧（W3） | 查 SKU 实时价格与库存、扣减库存 |

商品发布流程图

```mermaid
flowchart TD
    A["卖家提交发布请求<br/>名称 / 类目 / 属性值 / SKU 列表"] --> B{"登录态有效?"}
    B -->|"否"| B1["401 未登录"]
    B -->|"是"| B2{"当前身份是 SELLER?<br/>取 LoginUser.role"}
    B2 -->|"否（如 BUYER）"| C1["403 非卖家身份（4301）"]
    B2 -->|"是"| C{"该卖家存在且启用?<br/>identityId → UserAbility → Feign"}
    C -->|"否"| C1
    C -->|"是"| D{"类目存在且启用?"}
    D -->|"否"| D1["404 类目不存在（4001）"]
    D -->|"是"| E{"该类目必填属性是否全部非空?"}
    E -->|"否"| E1["400 必填属性缺失（4004）"]
    E -->|"是"| F{"至少 1 个 SKU 且价格 > 0 / 库存 >= 0?"}
    F -->|"否"| F1["400 价格或库存非法（4402 / 4403 / 4103）"]
    F -->|"是"| G["同一事务落库 SPU + SKU，状态 DRAFT"]
    G --> H["返回商品详情"]
```

> 上架（ON）复用 C–F 的全部校验，额外要求「至少 1 个启用且库存 >= 0 的 SKU」（4103）。

## 4. 领域模型

### 4.1 聚合划分

| 聚合根 | 内部对象 | 对应表 | 职责 |
|---|---|---|---|
| Category | CategoryAttribute（实体） | category + category_attribute | 类目树维护、类目使用哪些属性、各属性是否必填 |
| AttributeTemplate | 无 | attribute | 属性池：属性名、可选值、是否规格维度 |
| Product | Sku（实体）；Price、Stock（值对象） | product + sku | 发布、上下架、规格与价格库存 |

### 4.2 跨聚合引用规则（本次方案重点）

「属性可挂在多个类目、同一属性在不同类目下必填性不同」不能靠聚合根互相持有解决，统一按下面的方式建模：

| 关系 | 建模方式 | 放在哪 | 理由 |
|---|---|---|---|
| 类目 → 属性（一个类目多个属性） | 关系实体 `CategoryAttribute`，只存 `attributeId` + `required` + `sort` | 类目聚合内 `category/entity/` | 「类目需要哪些属性、各自是否必填」是**类目的配置**，写操作只改类目聚合 |
| 属性定义 | 独立聚合根 `AttributeTemplate` | 属性聚合 | 独立生命周期，可被 N 个类目复用；**不反向持有类目** |
| 属性 → 类目（反查被哪些类目使用） | 不建模型，走仓储查询方法（本期未落地，因此也不建 `attribute_id` 索引） | 查询 | 避免双向引用与双写 |
| 为什么不用 `AccountInfo` 式共享实体 | 属性不是类目的一部分 | — | 共享实体只适用于「同一份数据被多个聚合共同拥有」 |

**必填性放在哪个对象上（三选一）**

| 候选位置 | 判定 | 问题 |
|---|---|---|
| `AttributeTemplate.required` | ✗ | 同一属性在不同类目必填性不同，放属性上必然错 |
| `Category` 内 `Map<Long, Boolean>` | ✗ | 能表达必填但装不下 `sort`、无法建索引与查询、后续扩展全是补丁 |
| **`CategoryAttribute.required`** | ✓ | 语义正是「这个类目对这个属性的使用方式」 |

**装配落点（D25）**：PO → Domain 的**聚合装配在转换器里完成**——`CategoryPOConverter.toDomain(po, relations)` 负责单条装配，`toDomainList(pos, relations)` 负责批量（先按 `categoryId` 分组一次再逐条挂载）；仓储只负责把 `CategoryPO` 与 `CategoryAttributePO` 查出来，**不参与组装**。这样「转换」只有一个出口，字段是否齐全由转换器单测直接覆盖。

**读取侧（跨聚合数据组装）**：`CategoryQueryFacade` 查该类目绑定时只取 `attributeId + required + sort`（1 次 SQL），再由 `CategoryDomainFacade` 批量 `IN` 查属性池（1 次 SQL）回填成 `CategoryAttributeDTO`；**禁止 JOIN、禁止逐条查询（N+1）**，也禁止把 `CategoryAttribute` 直接透出到 client 层。

### 4.3 关键不变性

- 类目：同级不重名（4002）；父类目必须存在且启用（4001 / 4003）；`level = 父 level + 1`，顶级 `parentId = 0`、`level = 1`；改父级不得成环（4003）。
- 属性：属性池内名称唯一（4005）。
- 绑定：同一类目不能重复绑定同一属性（唯一索引 `uk_category_attribute`）；**保存语义为全量覆盖**——请求体即该类目最终的属性集合，未出现的属性即视为解绑（支持批量解绑）。
- 商品：类目必须存在且启用；该类目下所有 `required = true` 的属性必须全部填写且非空（4004）；至少 1 个 SKU；价格为正整数分（4402）；库存非负（4403）；发布后状态 `DRAFT`。
 - 发布权限：仅 `role = SELLER` 的登录身份可发布商品，`BUYER` 身份即使携带有效 Token 也不得发布（4301）；卖家校验使用 `identityId`（卖家 id），不得使用 `accountId`。
- 上架：复检类目启用、必填属性齐全、至少 1 个启用且库存 >= 0 的 SKU（4103）。
- 库存：扣减必须基于当前库存原子校验，扣减后不得为负（4202）。

### 4.4 状态

- `CommonStatusEnum`：`ENABLED(1, 启用)` / `DISABLED(0, 禁用)` —— 类目、SKU 状态。
- `ProductStatusEnum`：`DRAFT("DRAFT", 草稿)` / `ON("ON", 已上架)` / `OFF("OFF", 已下架)`。
- 约定：枚举携带 `code` + `message`，**领域对象只持有 code**（`Category.status: Integer`、`Product.status: String`），跨层与落库统一用 code。

## 5. 表结构

### category

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键，自增 |
| parent_id | bigint | 父类目 id，顶级为 0 |
| name | varchar(64) | 类目名 |
| level | int | 层级，顶级 1 |
| sort | int | 同级排序 |
| status | tinyint | 1 启用 / 0 禁用 |
| created_at / updated_at | bigint | 毫秒时间戳 |
| version | int | 版本号 |

索引：`uk_category_parent_name(parent_id, name)`（唯一索引同时承担同级重名校验与 `parent_id` 等值查询，不再重复建单列索引）。

### attribute（属性池）

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| name | varchar(64) | 属性名，属性池内唯一 |
| options | text | 可选值 JSON 数组 |
| sku_dimension | tinyint | 1 参与 SKU 规格 / 0 不参与 |
| created_at / updated_at | bigint | 时间 |
| version | int | 版本号 |

索引：`uk_attribute_name(name)`（`existsName` 命中；`list` 的 `LIKE '%kw%'` 为前置模糊，索引失效，故不额外建）。

### category_attribute（类目-属性关系）

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| category_id | bigint | 类目 id |
| attribute_id | bigint | 属性 id |
| required_flag | tinyint | 该类目下是否必填 |
| sort | int | 该类目下展示顺序 |
| created_at / updated_at | bigint | 时间 |
| version | int | 版本号 |

索引：`uk_category_attribute(category_id, attribute_id)`（左前缀覆盖 `findById(withAttributes=true)` / `removeAttributes`；本期无反查接口，不建 `attribute_id` 索引）。

### product

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| name | varchar(128) | 商品名 |
| category_id | bigint | 所属类目 |
| status | varchar(16) | DRAFT / ON / OFF |
| attributes | text | 属性值 JSON（属性名 -> 值） |
| created_at / updated_at | bigint | 时间 |
| version | int | 版本号 |

索引：`idx_product_category_status(category_id, status)`（分页固定按类目 + 状态过滤）；`status` 单列基数仅 3、`name` 为前置模糊，均不建。

### sku

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| product_id | bigint | 所属商品 |
| spec | varchar(128) | 规格描述，如 `颜色:白;尺码:M` |
| price | bigint | 单价，单位分 |
| stock | int | 库存，非负 |
| status | tinyint | 1 可售 / 0 不可售 |
| created_at / updated_at | bigint | 时间 |
| version | int | 版本号 |

索引：`uk_sku_product_spec(product_id, spec)`（左前缀覆盖「按商品加载 SKU」，不再重复建 `idx_sku_product`）；`deductStock` 走主键定位，不需要 `(id, stock)`。

> 条件更新 SQL 走 `WHERE id = ? AND stock >= ? AND status = 1`，`sku(id)` 主键索引即可满足。

### 5.6 索引评审（按仓储查询条件逐条反推）

> 原则：**索引跟着查询走，而不是跟着字段走**。唯一索引的左前缀可直接承担等值查询，因此不给同一列再建单列/复合索引。

| 查询来源 | 条件 | 使用的索引 | 结论 |
|---|---|---|---|
| `CategoryRepository.findById` | `id = ?` | 主键 | 已有 |
| `CategoryRepository.existsSiblingName` | `parent_id = ? AND name = ?` | `uk_category_parent_name` | 唯一索引直接命中 |
| `CategoryRepository.findById(id, withAttributes=true)` / `removeAttributes` | `category_id = ?` | `uk_category_attribute` 左前缀 | 复用，不另建 |
| `CategoryRepository.findAll` | `status = 1 ORDER BY sort, id` | 无 | 类目表量级小（教学版 < 100 行），全表扫描优于维护索引；若要优化是 `(status, sort)`，列入选修 |
| `AttributeTemplateRepository.existsName` | `name = ?` | `uk_attribute_name` | 复用 |
| `AttributeTemplateRepository.findByIds` | `id IN (...)` | 主键 | 已有 |
| `AttributeTemplateRepository.list` | `name LIKE '%kw%'` | 无 | 前置 `%` 无法走索引，建了也不会被用 |
| `ProductRepository.page` | `category_id = ? AND status = ?` | `idx_product_category_status` | 唯一真正需要单独建的复合索引 |
| `ProductRepository.page`（只传 status） | `status = ?` | 无 | 基数只有 3，优化器通常放弃索引；回表成本高于全扫 |
| `ProductRepository.page`（只传 keyword） | `name LIKE '%kw%'` | 无 | 同前置模糊 |
| `SkuRepository.findById` / `deductStock` | `id = ?`（+ `stock >= ?`） | 主键 | 单行定位，不需要 `(id, stock)` |
| 商品详情加载 SKU | `product_id = ?` | `uk_sku_product_spec` 左前缀 | 复用，不另建 `idx_sku_product` |

**结论：全部表共 5 个非主键索引**（4 个唯一 + 1 个复合普通索引），比「每个查询字段都建」少了 3 个冗余索引（`idx_category_parent`、`idx_sku_product`、`idx_category_attribute_attr`）。

---

## 6. 时序

> 统一调用链（§三.1）：`Controller → FacadeImpl(@Service) → Cmd/QueryFacade → DomainFacade → DomainService / Repository / Ability`。
> **Controller 禁止越过 FacadeImpl 直接调 Cmd/Query、DomainFacade 或 Repository。**

### 6.1 类目树（O(N)，1 次 SQL）

```mermaid
sequenceDiagram
    autonumber
    actor C as 调用方
    participant CC as CategoryController
    participant PF as ProductFacadeImpl
    participant QF as CategoryQueryFacadeImpl
    participant DF as CategoryDomainFacade
    participant CR as CategoryRepository

    C->>CC: POST /api/categories/tree（Bearer Token）
    CC->>PF: categoryTree()
    PF->>QF: tree()
    QF->>DF: listAll()
    DF->>CR: findAll()
    Note over CR: SQL: SELECT * FROM category WHERE status = 1 ORDER BY sort, id（1 次）
    CR-->>DF: List<Category>
    DF-->>QF: List<Category>
    QF->>QF: 构建 Map<Long, CategoryResponse> + 一次遍历挂 children
    Note over QF: O(N) 组装；parentId = 0 进 roots
    QF-->>PF: List<CategoryResponse>
    PF-->>CC: ApiResponse.success
    CC-->>C: 200
```

### 6.2 批量关联/解绑类目属性（update 全量覆盖）

```mermaid
sequenceDiagram
    autonumber
    actor C as 运营
    participant CC as CategoryController
    participant PF as ProductFacadeImpl
    participant CF as CategoryCmdFacadeImpl
    participant DF as CategoryDomainFacade
    participant AF as AttributeTemplateDomainFacade
    participant CR as CategoryRepository

    C->>CC: POST /api/categories/attributes/save（body: {categoryId, attributes:[...]}）
    CC->>PF: saveCategoryAttributes(request)
    PF->>CF: saveAttributes(categoryId, attributes)
    Note over CF: @Transactional
    CF->>DF: getById(categoryId)
    alt 类目不存在
        DF-->>C: 404 4001
    else 类目存在
        CF->>AF: findByIds(attributeIds)
        Note over AF: 跨聚合读：批量校验属性是否都存在
        alt 存在无效 attributeId
            AF-->>C: 404 资源不存在
        else 全部有效
            CF->>DF: overwriteAttributes(id, list)
            Note over DF: 差集 = 已绑定 - 本次提交 → 批量解绑（DELETE 语义在仓储内部）
            DF->>CR: saveAttributes(id, list) + removeAttributes(id, diff)
            Note over CR: 同一事务；唯一索引 uk_category_attribute 兜底
            CF-->>PF: 返回最新绑定（含属性定义 enrich）
            PF-->>CC: ApiResponse.success
            CC-->>C: 200
        end
    end
```

### 6.3 发布商品（含 Nacos + Feign 卖家校验）

```mermaid
sequenceDiagram
    autonumber
    actor S as 卖家
    participant PC as ProductController
    participant PF as ProductFacadeImpl
    participant CF as ProductCmdFacadeImpl
    participant UA as UserAbility
    participant US as user-service
    participant DF as ProductDomainFacade
    participant CR as CategoryRepository
    participant AR as AttributeTemplateRepository
    participant PR as ProductRepository

    S->>PC: POST /api/products/create（Bearer Token）
    PC->>PF: createProduct(request)
    PF->>CF: publish(request)
    Note over CF: @Transactional（本地事务）
    CF->>CF: 校验 LoginUser.role == SELLER
    alt 非卖家身份（如 BUYER）
        CF-->>S: 403 4301
    else 卖家身份
        CF->>UA: verifySellerEnabled(identityId)
    Note over UA,US: Nacos 服务发现 + RequestInterceptor 透传 Authorization
        UA->>US: GET /api/sellers/{identityId}
    alt 卖家不存在 / 禁用
        US-->>CF: 失败或 status=0
        CF-->>S: 403 4301
    else 卖家启用
        CF->>CR: findById(categoryId)
        alt 类目不存在或禁用
            CF-->>S: 404 4001
        else 类目正常
            CF->>DF: bindingsOf(categoryId)
            DF-->>CF: List<CategoryAttribute>（attributeId + required）
            CF->>AR: findByIds(requiredAttributeIds)
            CF->>CF: ProductDomainService.validatePublish(...)
            alt 缺必填属性 / 无 SKU / 价格库存非法
                CF-->>S: 400 4004 / 4103 / 4402 / 4403
            else 校验通过
                CF->>DF: create(product)
                DF->>PR: save(product) 与 saveAll(skus)
                Note over PR: 同一事务，SPU + SKU 原子落库；状态 DRAFT
                PR-->>CF: productId / skuIds 回填
                CF-->>PF: Product
                PF-->>PC: ApiResponse.success(ProductResponse)
                PC-->>S: 200
            end
        end
    end
    end
```

### 6.4 扣库存（条件更新，10 并发只成功 1 次）

```mermaid
sequenceDiagram
    autonumber
    actor T as 交易侧
    participant PC as ProductController
    participant PF as ProductFacadeImpl
    participant CF as ProductCmdFacadeImpl
    participant DF as ProductDomainFacade
    participant SR as SkuRepository
    participant DB as MySQL/H2

    T->>PC: POST /internal/skus/deduct（body: {skuId, quantity}）
    PC->>PF: deductStock(request)
    PF->>CF: deductStock(skuId, quantity)
    CF->>DF: deductStock(skuId, quantity)
    DF->>SR: findById(skuId)
    alt SKU 不存在
        DF-->>T: 404 4201
    else SKU 存在
        DF->>SR: deductStock(skuId, quantity)
        Note over SR,DB: SQL: UPDATE sku SET stock = stock - ? WHERE id = ? AND stock >= ? AND status = 1
        SR-->>DF: rows（影响行数）
        alt rows == 0
            Note over DF: 并发竞争后余量不足或不可售
            DF-->>T: 409 4202
        else rows == 1
            DF-->>PF: true
            PF-->>PC: ApiResponse.success(true)
            PC-->>T: 200
        end
    end
```

## 7. 接口设计

> **风格约定（D16/D19）**：**全部接口统一 `POST + JSON body`**——不用 GET，也不用 PUT；路径动词化（`create/update/tree/detail/page/list/save/on/off/deduct`），**路径变量一律收进 body**。
> 类目、属性、商品各一个 Controller；SKU 属商品聚合内实体，内部接口并入 `ProductController`，不单开 `InternalSkuController`。
> `Controller` 不实现 `ProductFacade`；`ProductFacadeImpl` 只标 `@Service`，不标 `@RestController`。
> 14 个接口的方法注解全部是 `@PostMapping`，`ProductFacade` 里**不出现** `@GetMapping` / `@PutMapping` / `@PathVariable`。

### 类目（CategoryController）

| 路径 | 说明 | body | 鉴权 | 核心错误 |
|---|---|---|---|---|
| /api/categories/create | 新增类目 | `{parentId, name, sort, status}` | 是 | 4001 / 4002 |
| /api/categories/update | 修改类目（含改父级） | `{id, parentId, name, sort, status}` | 是 | 4001 / 4002 / 4003 |
| /api/categories/tree | 类目树（O(N) 一次查询） | `{}` | 是 | 401 |
| /api/categories/attributes/save | **全量覆盖**类目属性（含批量解绑） | `{categoryId, attributes:[{attributeId, required, sort}]}` | 是 | 4001 / 4005 |
| /api/categories/attributes/list | 查该类目已挂载属性 | `{categoryId}` | 是 | 4001 |

### 属性（AttributeTemplateController）

| 路径 | 说明 | body | 鉴权 | 核心错误 |
|---|---|---|---|---|
| /api/attribute-templates/create | 新增属性（属性池） | `{name, options, skuDimension}` | 是 | 4005 |
| /api/attribute-templates/list | 属性池列表 | `{keyword}` | 是 | 401 |

### 商品与内部契约（ProductController）

| 路径 | 说明 | body | 鉴权 | 核心错误 |
|---|---|---|---|---|
| /api/products/create | 发布商品（SPU + SKU） | `{name, categoryId, attributes, skus}` | 是 | 4001 / 4004 / 4301 / 4402 / 4403 |
| /api/products/detail | 商品详情 | `{id}` | 是 | 4101 |
| /api/products/page | 分页 | `{page, size, keyword, status, categoryId}` | 是 | 400 |
| /api/products/on | 上架（复检） | `{id}` | 是 | 4004 / 4103 / 4101 |
| /api/products/off | 下架 | `{id}` | 是 | 4101 |
| /internal/skus/detail | 内部 SKU 查询（供 W3） | `{skuId}` | 是 | 4201 |
| /internal/skus/deduct | 内部扣库存 | `{skuId, quantity}` | 是 | 4201 / 4202 |

## 8. 关键方案

### 8.1 聚合边界与跨聚合引用

- 聚合间**只通过 ID 引用**，不持有对方聚合根对象；跨聚合数据在 `DomainFacade` 用 `enrich` 回填。
- 关系型语义（类目使用哪些属性、必填性）用**关系实体**表达，归属写操作更频繁/更自然的那个聚合（本次为类目）。
- 反查类需求（属性被哪些类目使用）一律走查询，不给模型加反向集合。
- 跨聚合校验（如保存绑定前校验属性存在）上收到 `CmdFacade` 编排，**禁止** `DomainFacade` 调另一个 `DomainFacade`。
- **调用链红线**：`Controller` 只依赖 `*FacadeImpl`；`FacadeImpl` 只做薄转发到 Cmd/Query；越层调用在 CR 直接打回。

### 8.2 类目树 O(N)

- `findAll()` 一次查出全部有效类目（按 `sort, id` 排序）；
- 先建 `Map<Long, CategoryResponse>`，再一次线序遍历：`parentId == 0` 入 `roots`，否则 `nodeMap.get(parentId).children.add(node)`；
- 复杂度 O(N)，数据库 IO 固定 1 次，**禁止递归查库**。

### 8.3 改父级防成环

- `newParentId == 0` 直接合法；
- 否则 `Set<Long> visited = new HashSet<>()`，`curr = newParentId`，循环：若 `curr.equals(id)` 或 `!visited.add(curr)` 抛 4003；否则 `curr = curr.parentId` 直到 0；
- 循环次数上限保护（`visited.size() > 1000` 抛 4003），防止历史脏数据导致死循环。

### 8.4 必填属性校验（跨聚合）

- 取该类目的 `CategoryAttribute` 绑定（1 次 SQL）；筛出 `required = true` 的 `attributeId`；
- 批量查属性池得到属性名（1 次 `IN` 查询）；
- 与 `Product.attributes` 的 key 比对，缺失或值空白即抛 4004；
- 校验逻辑放 `ProductDomainService.validatePublish(product, requiredNames)` 静态方法，数据由 `CmdFacade` 组装传入。

### 8.5 类目属性保存语义（全量覆盖 + 批量解绑）

- 请求体 = 该类目**最终**的属性绑定集合；
- 域内 diff：`toRemove = 已绑定 - 本次提交`，`toUpsert = 本次提交`；
- 同一事务内先 `removeAttributes(categoryId, toRemove)` 再 `saveAttributes(categoryId, toUpsert)`；
- 幂等：重复提交同一份集合不产生任何变化；空数组表示解绑该类目全部属性；
- 不提供单独的 DELETE 接口（D18）。

### 8.6 Nacos + OpenFeign Token 透传

- `product-service` 只通过 `domain/ability/UserAbility` 依赖卖家校验能力，`infrastructure-port` 提供 `UserAbilityImpl` 与 `UserProxy`；
- 登录 Token 由 user-service 签发：`subject = accountId`，claims 包含 `identityId`（买家 id 或卖家 id）、`role`、`name`；product 解析后写入 `LoginUser(accountId, identityId, role, name)`，跨服务契约字段不再使用语义含糊的 `userId`；
 - 身份类型枚举：user-service 在 `user-service-common` 提供 `UserTypeEnum`（`BUYER` / `SELLER`）；遵循 DDD 依赖方向，product 的 Application 层不得直接依赖 user-service 包，因此在 `product-service-common` 定义同值本地枚举 [UserTypeEnum]，token 中的 `role` 按枚举名称传输，解析时转为本地枚举，`LoginUser.role` 与发布校验均使用枚举而不再使用硬编码字符串；
 - 发布商品先从 `LoginUser` 校验 `role = SELLER`，再把 `identityId` 作为 `sellerId` 调用 `verifySellerEnabled`；`BUYER` 身份直接抛 4301，不发起 Feign 调用；
- `user-service-client` 依赖**只加在** `infrastructure-port`，`domain` 模块依赖树中不得出现；
- Feign 默认不带当前请求头，需 `RequestInterceptor` 从 `RequestContextHolder` 读取 `Authorization` 并写入 `RequestTemplate`（空值不写）；
- `@EnableFeignClients(basePackages = "com.xingyun.training.user.client.facade")`；
- 两类典型故障：下游未注册 → `LoadBalancer does not contain an instance`（503）；未透传 Token → 401。

### 8.7 条件更新防超卖

- 标准 SQL：`UPDATE sku SET stock = stock - ?, updated_at = ? WHERE id = ? AND stock >= ? AND status = 1`；
- **不使用手写 SQL 片段**：条件更新用 `LambdaUpdateWrapper.setDecrBy(SkuPO::getStock, qty).set(SkuPO::getUpdatedAt, now).eq(...).ge(...).eq(...)` 表达，列名由方法引用解析，杜绝字符串拼接（D24）；
- 影响行数为 0 时，先判 SKU 是否存在区分 4201 / 4202，禁止静默返回 false；
- 不使用 `SELECT ... FOR UPDATE`（教学版并发量下条件更新足够，且避免长事务锁等待）。

### 8.8 事务边界

- `@Transactional` 只加在 `CmdFacadeImpl` 的写方法；
- 发布商品：SPU + SKU 同事务；保存类目属性：diff 解绑 + upsert 同事务；
- 跨服务调用（Feign）放在本地事务内**前置**执行，失败直接抛出，不产生半截数据；
- 不引入 Seata；跨服务一致性靠「本地事务 + 条件更新 + 补偿（W3）」。

### 8.9 唯一性与并发兜底

- 先查一次给友好提示，数据库唯一索引兜底：`uk_category_parent_name`、`uk_attribute_name`、`uk_category_attribute`、`uk_sku_product_spec`；
- `DuplicateKeyException` 统一转 409。

### 8.10 类型约定

- 金额一律 `Long` 分；库存 `Integer`；时间一律 `Long` 毫秒；**禁止** `double`/`float`/`BigDecimal` 混用。

### 8.11 接口风格约定（D16）

| 场景 | 方法 | 路径形态 | 参数位置 |
|---|---|---|---|
| 查询（树/列表/详情/分页） | POST | `/api/<聚合>/<动作>` | JSON body |
| 新增 / 修改 / 上下架 / 覆盖式保存 | POST | `/api/<聚合>/<动作>` | JSON body（含 `id`） |
| 内部契约 | POST | `/internal/skus/<动作>` | JSON body |

好处：查询条件可扩展（分页 + 多筛选 + 排序）不用改 URL；前后端与 Feign 契约都是单一请求体对象；网关/日志按 body 归档更统一；**方法只有 POST 一种**，Controller/Facade 注解不再混用四种 Mapping，新人不会写错。

### 8.12 冻结给 W3 的内部契约

- `POST /internal/skus/detail`（body：`{skuId}`）→ `{id, productId, spec, price, stock, status}`；
- `POST /internal/skus/deduct`（body：`{skuId, quantity}`）→ `true`；不足返回 409 + `4202`；不存在 404 + `4201`；
- 上述两个路径、字段、错误码在 W2 S3 冻结，W3 支付域直接复用。

## 9. 错误码

| code | 说明 | HTTP |
|---|---|---|
| 0 | 成功 | 200 |
| 400 | 参数错误 | 400 |
| 401 | 未登录或登录已过期 | 401 |
| 403 | 无权限 | 403 |
| 404 | 资源不存在 | 404 |
| 409 | 资源冲突 | 409 |
| 500 | 系统异常 | 500 |
| 4001 | 类目不存在 | 404 |
| 4002 | 同级类目名称已存在 | 409 |
| 4003 | 类目父级不能成环 | 409 |
| 4004 | 必填属性缺失 | 400 |
| 4005 | 属性名称已存在 | 409 |
| 4101 | 商品不存在 | 404 |
| 4102 | 商品状态非法 | 400 |
| 4103 | 商品没有可售 SKU | 400 |
| 4201 | SKU 不存在 | 404 |
| 4202 | 库存不足 | 409 |
| 4301 | 当前身份不是卖家，或卖家不存在/已禁用 | 403 |
| 4401 | 状态值非法 | 400 |
| 4402 | 价格必须为正整数（分） | 400 |
| 4403 | 库存不能为负数 | 400 |

## 10. 测试

| 层级 | 覆盖内容 | 技术栈 |
|---|---|---|
| 0 枚举与值对象 | `Price`/`Stock` 非法入参、`ProductStatusEnum.from` 合法/未传/非法 | 纯 JUnit 5 |
| 1 Converter | `Domain ↔ PO`、`Domain → DTO`，覆盖 null 与 `attributes`/`options` 序列化 | 纯 JUnit 5，禁止 Mock，目标 100% |
| 2 DomainService | 同级重名 4002、父级不存在/禁用 4001、成环 4003（自指/子孙/已有环）、必填缺失 4004、无可用 SKU 4103 | 纯 JUnit 5 |
| 3 Repository / Facade 编排 | `Consumer` 局部更新只 set 变化字段；属性覆盖保存的 diff 计算；买家身份发布被 4301 拦截且无下游调用；卖家禁用时 `verify(productRepository, never())` | JUnit 5 + Mockito |
| 4 集成 | 类目树 1 次 SQL、批量绑定/解绑生效、发布校验、条件更新扣库存、Token 拦截、POST 查询接口 | `@SpringBootTest` + H2（禁止 Mock 数据库） |

并发用例：预置 `stock = 1`，10 线程 + 双 `CountDownLatch` 同时扣 1，断言成功 1 次、失败 9 次（均为 4202）、库内 `stock = 0`。

覆盖率：行 ≥ 70% / 分支 ≥ 50%，结业收口 80% / 60%；Converter 必须 100%。

## 11. 发布与回滚

- local：内存 H2（`mvn test` 与本地启动）；联调用 `tools/local-infra.sh` 的 Nacos + H2 TCP。
- dev/test-lz：注册到内部 Nacos（namespace `test`、group `DEFAULT_GROUP`），配置走 Data ID `product-service.yml`。
- 初始化脚本 `src/main/resources/schema.sql`；dev 环境建表由部署侧执行，应用不重建库。
- 回滚：表结构向后兼容（只加不删），代码回滚到上一 tag；配置回滚改 Nacos Data ID。
- 观察：`/actuator/health`、商品发布与扣库存日志（不打印敏感信息）。

## 12. 工作量

| 项 | 人日 |
|---|---|
| 1–6 步定义（领域/契约/编排/仓储/能力） | 1.5 |
| 类目 + 属性 + 绑定关系 | 1.5 |
| 商品发布 / 详情 / 分页 / 上下架 | 1.5 |
| 内部 SKU 查询 + 条件更新扣库存 | 1 |
| 四层单测 + 10 线程并发测试 | 1.5 |
| 跨服务联调（Nacos + Feign 透传） | 1 |
| 合计 | 8 |

## 13. 代码结构（已初始化）

```text
product-service
├── product-service-client        facade + request/response（对外契约，W3 复用）
├── product-service-common        domain/{constants,dto,response}、enums、exception、util
├── product-service-domain        aggregate/{category,attribute,product}、service、ability
├── product-service-application   controller、facade/{cmd,query,domain,impl}、converter、ability、config
├── product-service-infrastructure PO/Mapper/RepositoryImpl、MapStruct POConverter（静态 INSTANCE）
├── product-service-infrastructure-port rpc/user（UserProxy Feign + RequestInterceptor）
└── product-service-server        启动类 + bootstrap*.yml + schema.sql
```

### 13.1 应用层落点（3 个 Controller）

| Controller | 覆盖接口 |
|---|---|
| CategoryController | 类目增/改/树/属性覆盖保存/属性列表 |
| AttributeTemplateController | 属性池新增/列表 |
| ProductController | 商品发布/详情/分页/上下架 + 内部 SKU 查询/扣减 |

> 不设 `InternalSkuController`：SKU 是商品聚合内实体，内部契约与对外契约同属一个聚合，共用 `ProductController`。

## 14. 本次作业边界

- **已给**：7 个 Maven 模块、端口 8082、`schema.sql` 4 张表、`ProductFacade` 契约骨架、`TokenInterceptor`、`GlobalExceptionHandler`、本方案。
- **待补（本周边界）**：
  - 1–6 步定义：`Price`/`Stock` 值对象、枚举与错误码、契约按 §7 重写（查询转 POST、属性池、绑定覆盖保存）、Cmd/Query/DomainFacade、Repository/PO/空 Mapper、`UserAbility`。
  - 7–11 步实现：Converter、RepositoryImpl（含 `Consumer` 局部更新与条件更新）、`UserProxy` + Token 透传、DomainFacade/Service、Cmd/Query、3 个 Controller、四层单测 + 10 线程并发测试。
  - 打包 `user-service-client` 并在 `infrastructure-port` 引用；Nacos 双服务联调；启动类需 `@EnableFeignClients(basePackages = "com.xingyun.training.user.client.facade")`，server 需引入 `spring-cloud-starter-loadbalancer`（否则启动报 `No Feign Client for loadBalancing defined`）。
- **验收**：`mvn -f product-service/pom.xml clean test` 全绿；Swagger 可完成「建类目树 → 建属性 → 批量挂载属性 → 发布商品 → 上架 → 查 SKU → 扣库存成功/不足」；并发 10 抢 1 只成功 1 次。
