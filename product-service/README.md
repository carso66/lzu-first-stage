# product-service · 商品域

W2 商品域服务。使用 DDD 多模块结构，提供类目、属性模板、SPU/SKU、用户服务卖家校验及原子库存扣减。

## 启动

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export PATH=$JAVA_HOME/bin:$PATH
mvn -f product-service/pom.xml -DskipTests clean package
java -jar product-service/product-service-server/target/product-service-server-1.0.0-SNAPSHOT.jar
```

Swagger：http://localhost:8082/swagger-ui.html

默认 `local` 使用内存 H2。独立 H2、Nacos 联调和 `dev` 启动见 [环境配置与启动](../tools/README.md)。

## 范围

- 类目树：新增、修改、树查询；父/层级/排序/状态；防环、同级不重名。
- 属性模板：属性名、可选值、是否 SKU 维度、是否必填。
- 商品：SPU + SKU；类目、属性值、价格（分）、库存。
- 商品详情、列表、上下架。
- 内部接口：按 SKU 查询、扣库存（条件更新）。

## 依赖

- 用户服务：卖家登录、token、卖家信息。
- 数据库：mall_product。
- Nacos：注册/配置；无网关。
- 使用 Maven 单独构建前，先将同仓库的用户服务客户端安装到本地仓库：

```bash
mvn -f user-service/pom.xml -pl user-service-client -am install -DskipTests
```

商品发布需要携带 `Authorization: Bearer <token>`；服务会透传该请求头到 `user-service` 并校验卖家是否启用。类目树使用一次查询并在内存组装。扣库存采用 `stock >= quantity` 条件更新，受影响行数为零时返回 `4202`。

## 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/categories | 新增类目 |
| PUT | /api/categories/{id} | 修改类目 |
| GET | /api/categories/tree | 类目树 |
| POST | /api/attribute-templates | 新增属性模板 |
| GET | /api/attribute-templates | 属性模板列表 |
| POST | /api/products | 发布商品 |
| GET | /api/products/{id} | 商品详情 |
| GET | /api/products/page | 商品分页（支持 keyword、status、categoryId） |
| PUT | /api/products/{id}/on | 上架 |
| PUT | /api/products/{id}/off | 下架 |
| GET | /internal/skus/{skuId} | 内部 SKU 查询 |
| POST | /internal/skus/{skuId}/deduct | 内部扣库存 |

## 必修

- 类目树、属性模板、商品/SKU、上下架。
- 扣库存条件更新，库存不足返回明确错误。

## 选修

- 类目缓存；属性模板校验扩展；商品列表索引优化；图片/描述字段扩展。

## 文档

- [PRD](docs/PRD.md)

## 关键流程

```mermaid
flowchart TD
    A[卖家提交商品] --> B{卖家已启用?}
    B -- 否 --> X1[403 拒绝发布]
    B -- 是 --> C{类目存在且启用?}
    C -- 否 --> X2[拒绝发布]
    C -- 是 --> D{必填属性完整?}
    D -- 否 --> X3[4004 拒绝发布]
    D -- 是 --> E{含至少一个有效 SKU?}
    E -- 否 --> X4[拒绝发布]
    E -- 是 --> F[SPU + SKU 事务落库为 DRAFT]
    F --> G[上架前复检类目/属性/SKU]
    G --> H{校验通过?}
    H -- 否 --> X5[保持原状态]
    H -- 是 --> I[状态设为 ON]
```

```mermaid
sequenceDiagram
    actor Seller as 卖家
    participant C as ProductController
    participant F as ProductFacadeImpl
    participant Cmd as CmdFacadeImpl
    participant Tx as ProductPublishTransaction
    participant A as UserAbilityImpl/UserProxy
    participant U as user-service
    participant DB as 商品数据库
    Seller->>C: POST /api/products + Bearer Token
    C->>F: createProduct(request)
    F->>Cmd: publish(product)
    Cmd->>A: verifySellerEnabled(sellerId)
    Note over A,U: Nacos 发现 user-service；Feign 拦截器透传 Authorization
    A->>U: GET /api/sellers/{sellerId}
    alt 卖家不存在或禁用
        U-->>Cmd: 拒绝，HTTP 403
    else 卖家启用
        Cmd->>Cmd: 校验类目、必填属性、Price/Stock
        Cmd->>Tx: publish(product)
        Note over Tx,DB: 本地 @Transactional；Feign 调用已在事务外完成
        Tx->>DB: 保存 SPU 与 SKU（DRAFT）
        DB-->>Tx: 商品与 SKU 已保存
        Tx-->>Cmd: Product
        Cmd-->>F: Product
        F-->>C: ProductResponse
        C-->>Seller: ProductResponse
    end
```

```mermaid
sequenceDiagram
    participant W3 as 交易服务
    participant C as ProductController
    participant F as ProductFacade/CommandFacade
    participant R as SkuRepository
    participant DB as MySQL/H2
    W3->>C: POST /internal/skus/{skuId}/deduct
    C->>F: deductStock(skuId, quantity)
    F->>R: findById(skuId)
    R->>DB: SELECT sku
    F->>R: deductStock(skuId, quantity)
    R->>DB: UPDATE ... WHERE id=? AND stock>=? AND status=1
    DB-->>R: affected rows
    alt updated = 1
        R-->>F: success
        F-->>W3: 200
    else updated = 0
        R-->>F: failure
        F-->>W3: 409 / 4202 STOCK_NOT_ENOUGH
    end
```

## W2 任务

1. 读 PRD，画类目/属性/商品的聚合和表。
2. 初始化 product-service，接 Nacos 和用户 token 校验。
3. 实现类目、属性、商品/SKU、上下架。
4. 实现内部 SKU 查询和扣库存。
5. 单测 + Swagger + PR。
