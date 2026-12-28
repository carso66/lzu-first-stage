# product-service · 商品域

W2 项目。DDD 多模块骨架已初始化，可编译/启动；W2 补业务实现。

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
| GET | /api/products/page | 商品分页 |
| PUT | /api/products/{id}/on | 上架成功返回布尔值 `data: true` |
| PUT | /api/products/{id}/off | 下架 |
| GET | /internal/skus/{skuId} | 内部 SKU 查询 |
| POST | /internal/skus/{skuId}/deduct | 内部扣库存，可选 deductRequestId 启用幂等 |
| POST | /internal/skus/{skuId}/restore | 按原编号全量回补库存，重复调用仅加回一次 |

## 必修

- 类目树、属性模板、商品/SKU、上下架。
- 扣库存条件更新，库存不足返回明确错误。

## 选修

- 类目缓存；属性模板校验扩展；商品列表索引优化；图片/描述字段扩展。

## 文档

- [PRD](docs/PRD.md)
- [test-lz 测试环境部署操作](docs/DEPLOY-TEST-LZ.md)

## W2 任务

1. 读 PRD，画类目/属性/商品的聚合和表。
2. 初始化 product-service，接 Nacos 和用户 token 校验。
3. 实现类目、属性、商品/SKU、上下架。
4. 实现内部 SKU 查询和扣库存。
5. 单测 + Swagger + PR。


## 第三周身份与库存接口约定

- User 登录返回的 accountId 是账号编号，userId 按角色对应 buyerId 或 sellerId。仅有账号且未建立买家档案时，userId 为空。身份映射更新后须重新登录获取 Token。
- POST /internal/skus/{skuId}/deduct 要求有效登录、BUYER 角色以及非空买家业务 ID。未登录返回 401，卖家或缺少买家档案身份返回 403。
- Pay 下单入口通过 User 查询当前买家档案，核对其 accountId 与登录账号一致且买家启用。Product 的买家角色检查不会实时查询买家状态。
- Product 扣库存仍校验商品 ON、SKU 启用和库存足够。商品不可售与扣减失败目前统一返回 409 / 4202，Pay 须结合预检结果处理。
- SKU 响应的 id 映射为 Pay.SkuInfo.skuId，productId 用于查询商品详情，商品名取详情 name。SKU 的 status=1 与商品 status=ON 分别检查。
- 上架成功固定返回 {"code":0,"message":"success","data":true}。库存扣减成功也返回 data=true，失败时抛出业务异常。
- 本次范围为买家身份映射与角色校验，服务调用身份、库存回补和扣减幂等需另行设计。持有效买家 Token 的直接请求仍可调用库存接口。

新增库存回补和编号幂等的字段、错误码及部署步骤见 [W3 库存接口说明](docs/W3-STOCK-API.md)。已有库使用 docs/sql/V20261224__add_stock_deduction.sql 增量建表。


## 可执行 JAR 打包

在仓库根目录执行以下命令，或在 IDEA 的 Maven 面板选择 product-service 父项目的 Lifecycle → package。

```powershell
mvn -f product-service/pom.xml clean package
```

运行包位于 product-service/product-service-server/target/product-service-server-1.0.0-SNAPSHOT.jar。server 模块使用 Spring Boot Maven 插件重新打包，运行方式为 java -jar 后接该文件路径。使用 Java 21，启动参数可接在文件名后覆盖端口、数据源与服务发现配置。生成的 .jar.original 为重新打包前的普通 JAR。

本版运行包已在独立本机测试端口实测健康检查和回补 OpenAPI 定义。H2 内存数据不随 JAR 分发。库存回补的表结构与上线步骤见 docs/W3-STOCK-API.md。
