# 【技术方案】第一阶段训练 商品服务 V1.3

## 文档变更日志

| 日期 | 版本 | 改动人 | 内容 |
|---|---|---|---|
| 2026-11-28 | 1.0.0 | 训练项目组 | 初始化 |
| 2026-12-15 | 1.1.0 | 学员 | S1 需求评审：补类目防成环、条件更新防超卖、跨服务卖家校验、商品发布时序图 |
| 2026-12-25 | 1.2.0 | 学员 | 三服务联调对齐：新增 restore 接口、SkuResponse.productName、sku_deduct_record 表、/internal/** 鉴权、4203 错误码；修复 deduct 卖家鉴权（详见 §15） |
| 2026-12-30 | 1.3.0 | 学员 | 修复下架商品仍可下单/扣减：内部 getSku 返回可售状态（product.status=ON 且 sku.status=1 才为 1），扣减库存同样校验可售状态，下架/草稿不可售不可扣减 |


## 1. 术语

| 术语 | 说明 |
|---|---|
| 类目 Category | 商品分类树聚合根，支持多级父子层级、排序与启停控制 |
| 属性模板 AttributeTemplate | 挂在指定类目下的属性定义聚合根，含属性名、可选值、是否规格维度、是否必填 |
| SPU / Product | 商品聚合根，描述共性信息（名称、所属类目、上下架状态、通用属性值） |
| SKU | 商品聚合内的库存单元实体，描述销售规格、单价（整数分）、库存、启停 |
| Price | 价格值对象，统一用 Long「分」表示，严禁 double |
| Stock | 库存值对象，非负整数 |
| 卖家校验 | 跨服务调用 user-service 校验当前卖家账号存在且启用 |

## 2. 需求与范围

- 类目：新增/修改（父类目、层级、排序、启停；同级重名拦截、修改父类目防成环）、完整树查询。
- 属性模板：新增/列表；所属类目须存在；同一类目下属性名不重复；支持按类目筛选。
- 商品：发布（SPU + 至少 1 个 SKU，落库为草稿态）、详情/分页（关键词/状态/类目筛选）、上架（复检）/下架。
- 交易支撑：规格查询（实时单价、库存、可售状态）、库存扣减（原子、防超卖）。本周只交付这 2 个内部接口的原子能力；交易侧完整「查价 → 抢购」链路属 W3 支付域。
- 不做：品牌管理、营销促销价/优惠券、多仓库存中心、自动生成多规格组合矩阵、图片/富文本存储服务。

## 3. 用例

| 角色 | 用例 |
|---|---|
| 运营 | 建立类目树、为类目配置属性模板、启停类目 |
| 卖家 | 发布商品、查看/编辑商品、上架/下架 |
| 交易侧（W3 支付域） | 规格查询、库存扣减（经 `ProductFacade` 内部接口） |

卖家发布商品业务流程图

```mermaid
flowchart TD
    A["卖家提交商品<br/>名称/类目/属性值/规格列表"] --> B{"登录与卖家身份有效?"}
    B -->|"否"| C["401/403 拒绝<br/>无写入"]
    B -->|"是"| D{"所属类目存在且启用?"}
    D -->|"否"| E["404 类目不存在<br/>拒绝"]
    D -->|"是"| F{"必填属性齐全且非空?"}
    F -->|"否"| G["4004 必填属性缺失<br/>拒绝"]
    F -->|"是"| H{"至少1个SKU且价格Long分/库存非负?"}
    H -->|"否"| I["400 参数/业务校验失败<br/>拒绝"]
    H -->|"是"| J["SPU+SKU 同一事务落库<br/>初始状态 DRAFT"]
    J --> K["发布成功"]
```

## 4. 领域模型

### 4.1 聚合划分

| 聚合根 | 内部对象 | 职责 |
|---|---|---|
| Category | —（基础字段） | 层级、同级排序、启停、父类目变更防成环 |
| AttributeTemplate | —（基础字段） | 属性定义、可选值、规格维度、必填标记 |
| Product | Sku（实体，1:N）、Price（VO）、Stock（VO） | SPU 共性 + 多个 SKU 明细、发布/上下架、扣库存 |

### 4.2 关键不变性

- 顶级类目 `parentId=0、level=1`；子类目 `level = 父.level + 1` 且父类目必须启用；层级不设上限（当前业务三级够用，实现不写死 maxLevel，靠 `level=父+1` 动态算）。
- 同一上级类目下类目名唯一；修改 `parentId` 绝不能成环（不能指向自身或自身子孙）。
- 同一类目下属性名唯一；属性所属类目必须存在。
- 价格只挂在 SKU：商品属性（描述性参数，`skuDimension=0`）不影响价格；销售属性（规格维度 `skuDimension=1`）决定 SKU 规格，进而决定价格。
- 发布商品：卖家启用、类目存在且启用、该类目下必填属性齐全、至少 1 个 SKU、价格 Long 分、库存非负。
- 扣库存必须 `stock >= quantity` 且 SKU 可售，库存绝不扣成负数。

### 4.3 状态

- Category.status：1 启用、0 禁用。
- AttributeTemplate.skuDimension：1 规格维度、0 非规格；requiredFlag：1 必填、0 非必填。
- Product.status：DRAFT 草稿 / ON 已上架 / OFF 已下架。
- Sku.status：1 启用、0 禁用。
- 内部 getSku 返回的 SkuResponse.status 为「可售状态」：仅当所属商品 status=ON 且 SKU status=1 时为 1，否则为 0（商品下架/草稿或 SKU 禁用均不可售），交易侧据此拒绝下单。
- 内部 deductStock 扣减库存同样校验可售状态：商品下架/草稿或 SKU 禁用时直接 SKU_NOT_FOUND(4201)，不扣减。

## 5. 表结构

### category

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键，自增 |
| parent_id | bigint | 上级类目 id，顶级为 0 |
| name | varchar(64) | 类目名 |
| level | int | 层级，顶级 1，子类目 = 父 + 1 |
| sort | int | 同级排序值 |
| status | tinyint | 1 启用 / 0 禁用 |
| created_at / updated_at | bigint | 时间 |
| version | int | 版本号 |

索引：idx_category_parent(parent_id)。

### attribute_template

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| category_id | bigint | 所属类目 id |
| name | varchar(64) | 属性名 |
| options | text | 可选值集合 |
| sku_dimension | tinyint | 1 规格维度 / 0 非规格 |
| required_flag | tinyint | 1 必填 / 0 非必填 |
| created_at / updated_at | bigint | 时间 |
| version | int | 版本号 |

索引：idx_attribute_category(category_id)。

### product

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| name | varchar(128) | 商品名称 |
| category_id | bigint | 所属类目 id |
| status | varchar(16) | DRAFT / ON / OFF，默认 DRAFT |
| attributes | text | 商品属性值集合 |
| created_at / updated_at | bigint | 时间 |
| version | int | 版本号 |

索引：idx_product_category_status(category_id, status)。

### sku

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| product_id | bigint | 所属商品 id |
| spec | varchar(128) | 规格描述 |
| price | bigint | 单价（分，Long） |
| stock | int | 库存，非负 |
| status | tinyint | 1 启用 / 0 禁用 |
| created_at / updated_at | bigint | 时间 |
| version | int | 版本号 |

索引：idx_sku_product(product_id)。

## 6. 时序

### 6.1 发布商品（核心链路：卖家鉴权 → 类目 → 属性 → SKU → 落库事务）

```mermaid
sequenceDiagram
    autonumber
    actor S as 卖家调用方
    participant C as ProductController
    participant F as ProductFacadeImpl
    participant CF as ProductCmdFacadeImpl
    participant U as UserAbility/UserProxy(Feign)
    participant US as user-service(8081)
    participant R as Product/SkuRepository

    S->>C: POST /api/products（带 Bearer Token）
    C->>F: createProduct(Request)
    F->>CF: publish(Request)
    CF->>U: verifySellerEnabled()
    Note over U: Nacos 服务发现 + RequestInterceptor 透传 Token
    U->>US: GET /api/sellers/{sellerId}（SellerFacade.detail）

    alt 卖家不存在或状态禁用
        US-->>CF: 禁用/不存在
        CF-->>S: 拒绝发布（HTTP 403）
    else 卖家启用
        Note over CF: 校验类目启用、必填属性(4004)、Price(Long分)、Stock(>=0)
        Note over CF,R: @Transactional 原子落库 SPU + SKU(DRAFT)
        CF->>R: save(product) + saveAll(skus)
        R-->>S: 返回 ProductResponse（含 id）
    end
```

> 关键点（对应「同时保证本地事务和远程事务」）：远程卖家校验（`verifySellerEnabled`）发生在 `@Transactional` 本地事务**之前**，product 只关心校验结果，不参与 user-service 的事务；`@Transactional` 只包住 SPU+SKU 的原子落库，因此不引入分布式事务。

### 6.2 类目树查询（O(N) 一次查库）

    Client → CategoryFacade.tree
      → CategoryQueryFacade.tree
        → CategoryDomainFacade.tree
          → CategoryRepository.findAll（一次 SELECT * FROM category）
        → Map<Long, List<Category>> 按 parentId 分组、按 sort 升序
        → 一次遍历挂接 children（O(N)，零递归查库）

### 6.3 修改父类目防成环（Set 向上追溯）

    Client → CategoryFacade.update（含 parentId）
      → CategoryCmdFacade.update
        → CategoryDomainService.changeParent(category, newParentId)
          → parentId == id 直接抛 CATEGORY_CYCLE(4003)
          → 从 newParentId 沿 parentId 向上追溯，用 Set<Long> visited 记录
          → 遇到自身或 visited.add 返回 false（已有环）→ 抛 CATEGORY_CYCLE(4003)
        → CategoryRepository.update（Consumer 局部更新）

### 6.4 库存扣减（条件更新 + 影响行数判定，防超卖）

```mermaid
sequenceDiagram
    autonumber
    actor T as 交易侧(W3)
    participant C as SkuInternalController
    participant F as ProductFacadeImpl
    participant QF as ProductQueryFacadeImpl
    participant SD as ProductDomainFacade
    participant SR as SkuRepository

    T->>C: POST /internal/skus/{skuId}/deduct {"quantity":1}
    Note over C: quantity 至少为 1，否则 400
    C->>F: deductStock(skuId, quantity)
    F->>QF: deductStock(skuId, quantity)
    QF->>SD: deductStock(skuId, quantity)
    SD->>SR: findById(skuId)
    alt SKU 不存在
        SD-->>T: 404 {"code":4201}
    else SKU 存在
        SD->>SR: deductStock(skuId, quantity)
        Note over SR: SQL: UPDATE sku SET stock=stock-?,updated_at=? WHERE id=? AND stock>=? AND status=1
        alt 影响行数 == 0
            SD-->>T: 409 {"code":4202 库存不足}
        else 影响行数 == 1
            SD-->>T: 200 {"code":0}（余量已原子扣减）
        end
    end
```

### 6.5 上架（复检前置条件）

    Client → ProductFacade.onShelf(productId)
      → ProductCmdFacade.onShelf
        → 复检：类目启用、必填属性齐全、至少 1 个启用且库存非负的 SKU
        → ProductRepository.update（status=ON）
      → 校验不过抛业务异常，商品维持原状态

## 7. 接口设计

### 商品域（10 对外）

| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| POST | /api/categories | 新增类目（同级不重名、算 level） | 是 |
| PUT | /api/categories/{id} | 修改类目（改 parentId 须防环） | 是 |
| GET | /api/categories/tree | 类目树（O(N) 一次查询组装） | 是 |
| POST | /api/attribute-templates | 新增属性模板（同类目属性名不重） | 是 |
| GET | /api/attribute-templates | 属性模板列表（可选 categoryId） | 是 |
| POST | /api/products | 发布商品（校验卖家、类目、必填属性、SKU） | 是 |
| GET | /api/products/{id} | 商品详情（SPU + 全部 SKU） | 是 |
| GET | /api/products/page | 商品分页（keyword/status/categoryId） | 是 |
| PUT | /api/products/{id}/on | 上架（复检类目，必填属性与可用 SKU） | 是 |
| PUT | /api/products/{id}/off | 下架（下架不影响历史订单）                 | 是 |

### 交易支撑（2 内部，供 W3 支付域）

| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| GET | /internal/skus/{skuId} | 规格查询（实时价/库存/可售） | 是 |
| POST | /internal/skus/{skuId}/deduct | 条件更新扣库存（防超卖） | 是 |

## 8. 关键方案

### 8.1 卖家鉴权（跨服务 Feign + Token 透传）

- 调用链：`ProductCmdFacadeImpl → UserAbility → UserAbilityImpl → UserProxy(@FeignClient) → user-service(GET /api/sellers/{sellerId})`。
- `UserAbility` 接口在 `domain/ability/user/`；`UserAbilityImpl`、`UserProxy` 在 `infrastructure-port`。
- product 通过依赖 `user-service-client` 复用 `SellerFacade`、`SellerResponse`、`ApiResponse` 类型；`SellerResponse.status` 1 启用 / 0 禁用，据此拒绝发布（HTTP 403）。
- 为什么必须透传 Token：OpenFeign 默认不带当前线程请求头，user-service 同样拦截 `/api/**`，不透传会 401。
- 透传要点：在 `infrastructure-port` 定义 `FeignAuthInterceptor implements RequestInterceptor`，从 `RequestContextHolder` 读当前 `Authorization`，非空则写入 `RequestTemplate.header("Authorization", token)`。
- 边界：port 层只放防腐与跨服务技术（`UserProxy`/`UserAbilityImpl`/`FeignAuthInterceptor`），不承载商品域业务规则（发布校验、类目、库存等规则一律在 domain/cmd 层消费 UserAbility 结果完成）。

### 8.2 类目树 O(N) 与 Set 防成环

- 组装：禁止 for 循环递归查库（N+1）。一次性 `findAll()`，用 `Map<Long, List<Category>>` 按 parentId 分组排序后一次遍历挂 children，O(N)、1 次 IO。
- 防成环：见 §6.3，用 `Set<Long> visited` 向上追溯，遇到自身或重复节点即抛 CATEGORY_CYCLE(4003)。

### 8.3 价格与库存

- 价格统一用 Long「分」，严禁 double / BigDecimal 混用。
- 库存 int 非负；扣减数量至少为 1。

### 8.4 事务

- 发布商品：SPU + SKU 同一本地事务，用 `@Transactional`（只包本地落库）。
- 远程卖家校验发生在事务之前，不做分布式事务；product 只有一个库。
- 上架复检、类目改父、下架等单表更新，按 user-service 样板用 Consumer 局部更新。

### 8.5 防超卖

- 反例：先 `SELECT stock` → Java 判断 → 再 `UPDATE`，即使加了 `@Transactional` 也会并发读同一旧值扣成负数。
- 标准 SQL：`UPDATE sku SET stock = stock - #{qty}, updated_at = #{now} WHERE id = #{skuId} AND stock >= #{qty} AND status = 1`（只走主键行锁，杜绝锁全表）。
- 判定：先 `findById` 确认存在（否则 SKU_NOT_FOUND 4201），执行条件更新拿影响行数，`rows == 0` 抛 STOCK_NOT_ENOUGH(4202)，禁止静默返回 false。

### 8.6 Nacos / Feign

- local 默认关闭注册，联调时启用本机 Nacos；product 端口 8082，user-service 端口 8081。
- Feign 调 user-service 时若停服会报 `LoadBalancer does not contain an instance for the service user-service`，据此快速定位 503。
- 无网关，接口直连。

## 9. 错误码

错误码统一收口在 `common/exception/ProductServiceErrorCode`

| 枚举常量 | code | 说明 |
|---|---|---|
| SUCCESS | 0 | 成功 |
| PARAM_ERROR | 400 | 参数错误 |
| UNAUTHORIZED | 401 | 未登录或登录已过期 |
| FORBIDDEN | 403 | 无权限 |
| NOT_FOUND | 404 | 资源不存在 |
| CONFLICT | 409 | 资源冲突 |
| INTERNAL_ERROR | 500 | 系统异常 |
| CATEGORY_NOT_FOUND | 4001 | 类目不存在 |
| CATEGORY_NAME_EXISTS | 4002 | 同级类目重名 |
| CATEGORY_CYCLE | 4003 | 类目不能成环 |
| ATTRIBUTE_REQUIRED | 4004 | 必填属性缺失 |
| PRODUCT_NOT_FOUND | 4101 | 商品不存在 |
| SKU_NOT_FOUND | 4201 | SKU 不存在 |
| STOCK_NOT_ENOUGH | 4202 | 库存不足 |

业务码 → HTTP 状态映射（由 GlobalExceptionHandler 统一转换）：

| HTTP | 对应 ErrorCode |
|---|---|
| 400 | PARAM_ERROR(400)、CATEGORY_CYCLE(4003)、ATTRIBUTE_REQUIRED(4004)、无可用 SKU 上架 / 负库存 |
| 401 | TokenInterceptor 直接拦截（未带 Bearer Token 或 JWT 过期） |
| 403 | Feign 调 user-service 验卖家（不存在或禁用） |
| 404 | CATEGORY_NOT_FOUND(4001)、PRODUCT_NOT_FOUND(4101)、SKU_NOT_FOUND(4201) |
| 409 | CATEGORY_NAME_EXISTS(4002)、DuplicateKeyException、STOCK_NOT_ENOUGH(4202) |

## 10. 测试

- 单元：CategoryDomainService（防成环）、AttributeTemplateDomainService（重名校验）、ProductDomainService（发布校验）、SkuRepository 条件更新。
- 集成：发布商品（SPU+SKU 落库、缺必填属性/非法价格/负库存拦截）、类目树 O(N)、跨服务卖家校验（Mock UserProxy）、上架复检。
- 并发：10 线程 `CountDownLatch` + 真实 H2 抢最后 1 件库存，三断言：`success==1`（恰好 1 人抢到）、`rejected==9`（均精确捕获 STOCK_NOT_ENOUGH/4202）、`stock==0`（绝不扣成负数）。
- 覆盖率：第一阶段目标行 70%/分支 50%，收口 80%/60%。
- 一条命令：`mvn -f product-service/pom.xml clean test`。

## 11. 发布与回滚

- local 使用 H2，dev 使用内部 MySQL。
- 初始化脚本：`product-service-server/src/main/resources/schema.sql`（4 张表）。
- 回滚：只加不删；表结构变更向后兼容；代码回滚到上一 tag。
- 观察：启动日志、/actuator/health、类目树查询接口。

## 12. 工作量

| 项 | 人日 |
|---|---|
| 类目 + 属性模板 | 1.5 |
| 商品发布/详情/分页/上下架 | 2 |
| 跨服务卖家校验（UserProxy + 透传） | 1 |
| 扣库存防超卖 + 并发测试 | 1.5 |
| 测试 + 文档 | 1 |
| 合计 | 7 |

## 13. 代码结构（按标准包结构补齐）

    product-service
    ├── product-service-client       client/facade + client/domain/{request,response}/<聚合>（ProductFacade、*Request/*Response）
    ├── product-service-common       common/exception(ProductServiceErrorCode)、common/domain/constants(ProductApiConstants、PageConstants)、common/domain/{dto,response}、common/enums/<聚合>、common/util
    ├── product-service-domain       aggregate/<聚合>/{root,entity,valueobject,repository}、service(静态*DomainService)、ability/user
    ├── product-service-application  controller、facade/{cmd,query,domain,impl/<领域>}、domain/{request,response}(VO)、converter(Request/VO/Converter)、ability、config
    ├── product-service-infrastructure db/{entity(PO),mapper,converter(POConverter),repository(RepositoryImpl)}、config
    ├── product-service-infrastructure-port ability/user(UserAbilityImpl)、rpc/user(UserProxy + Feign RequestInterceptor)
    └── product-service-server       启动类 + bootstrap*.yml + schema.sql

## 14. 第二周作业边界（11 步开发顺序）

已给（骨架）：7 个 Maven 子模块、8082 端口、schema.sql 4 张表、`ProductFacade` 接口、4 个 `*Repository` 接口、`TokenInterceptor`、`GlobalExceptionHandler`。

待补（严格按 11 步先定义后实现）：

| 步 | 模块 | 内容 |
|---|---|---|
| ① | common & domain | 补 `Price`/`Stock` 值对象；`ErrorCode` 重命名 `ProductServiceErrorCode` 并移入 common/exception（延后执行） |
| ② | client | `CategoryUpdateRequest` 补 `parentId`；`page` 补 `categoryId` |
| ③ | application | 定义 Category/Attr/Product 的 Cmd/Query 接口 |
| ④ | domain 服务 | 定义 `*DomainFacade` 与静态 `*DomainService` 签名 |
| ⑤ | infrastructure | 定义 4 组 `*PO`、空 `*Mapper`、校对 schema.sql |
| ⑥ | domain/ability | 定义 `UserAbility(verifySellerEnabled)` 接口 |
| ⑦ | 仓储落地 | 静态 `*POConverter` + `*RepositoryImpl`（含条件更新） |
| ⑧ | 跨服务落地 | port 层实现 `UserAbilityImpl` + `UserProxy(Feign)` + 透传 |
| ⑨ | 领域落地 | 实现 `*DomainService` 规则 + `*DomainFacadeImpl` |
| ⑩ | 用例编排 | 实现 `*CmdFacadeImpl(@Transactional)` + Mockito 测 |
| ⑪ | 入口与全测 | 拆 `*Controller` + `FacadeImpl(@Service)` + 10 抢 1 |

验收：`mvn -f product-service/pom.xml clean test` 全绿；Swagger/curl 可完成「运营建类目树 → 配属性模板 → 卖家发布商品 → 上架 → 交易侧查规格/扣库存」，10 线程抢 1 件仅 1 成功。

---

## 15. 三服务联调对齐修改（跨服务落地）

> 本块记录与 pay-service / user-service 联调对齐后，product-service 相对 V1.1 的新增与修改（依据三服务联调已拍板决策 Q3、Q6/N2、N3/N4/N6）。范围仅限「交易支撑内部接口」与鉴权，商品域对外 `/api/**` 契约不变。

### 15.1 新增

| 类别 | 内容 |
|---|---|
| 接口 | `POST /internal/skus/{skuId}/restore`：回补库存（`stock = stock + qty`），兼卖家手动补库存 |
| 字段 | `SkuResponse` 新增 `productName`（String，商品名，取自 `Product.name`），`getSku` 联查回填 |
| 表 | `sku_deduct_record` 扣减记录表（支撑 restore 幂等）+ 唯一索引 `uk_deduct_request_id` |
| 鉴权 | `InternalRoleInterceptor`：`/internal/**` 仅允许 `BUYER` 或 `SELLER`；restore 对 BUYER 校验扣减记录归属 |
| 错误码 | `4203 DEDUCT_RECORD_NOT_FOUND`（扣减记录不存在） |

### 15.2 修改

| 类别 | 内容 |
|---|---|
| deduct 语义 | 带 `deductRequestId` = 买家下单扣库存（写扣减记录，供 restore 幂等回补）；不带 = 卖家手动扣库存 |
| deduct 鉴权 | 无 `deductRequestId` 分支补 `SellerRoleGuard.assertSeller()`（修复 BUYER 可任意扣库存的越权缺陷，落实「卖家写操作验 `role==SELLER`」） |
| 表结构 | `schema.sql` 由 4 张表 → 5 张表（新增 `sku_deduct_record`） |
| 错误码表 | 新增 `4203 DEDUCT_RECORD_NOT_FOUND`（HTTP 映射 404） |

### 15.3 交易支撑内部接口契约（对齐后）

| 方法 | 路径 | 请求体 | 鉴权 |
|---|---|---|---|
| GET | /internal/skus/{skuId} | — | 登录 + BUYER/SELLER |
| POST | /internal/skus/{skuId}/deduct | `{quantity≥1, deductRequestId?}` | 带 deductRequestId 需 BUYER；不带需 SELLER |
| POST | /internal/skus/{skuId}/restore | `{quantity≥1, deductRequestId?}` | 带 deductRequestId 需 BUYER 且校验归属；不带需 SELLER |

### 15.4 restore 幂等机制

- 买家补偿路径（带 `deductRequestId`）：`sku_deduct_record` 唯一索引 `uk_deduct_request_id` 保证同一 `deductRequestId` 仅一条记录；restore 先按 `deductRequestId` 查记录（不存在抛 `4203`），记录状态 `DEDUCTED → RESTORED` 用条件更新（`WHERE deduct_request_id=? AND status='DEDUCTED'`），影响行数为 0（已 RESTORED）直接幂等返回，库存不重复加。
- 卖家手动补库存路径（不带 `deductRequestId`）：直接 `stock = stock + qty`，不写扣减记录。

### 15.5 sku_deduct_record 表结构

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键，自增 |
| deduct_request_id | varchar(128) | 扣减请求编号，唯一 |
| sku_id | bigint | SKU id |
| quantity | int | 扣减数量 |
| buyer_id | bigint | 买家 id（卖家路径为空） |
| account_id | bigint | 账号 id（卖家路径为空） |
| status | varchar(16) | DEDUCTED / RESTORED |
| created_at / updated_at | bigint | 时间 |

索引：`uk_deduct_request_id(deduct_request_id)`（唯一）。
