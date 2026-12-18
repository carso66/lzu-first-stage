# product-service · 商品域

W2 商品服务包括类目、属性模板、SPU/SKU、上下架和供 W3 调用的库存接口。

## 启动

在仓库根目录使用 JDK 21。首次构建先将本仓库的 W1 用户服务客户端及其依赖安装到 Maven 本地仓库。

```bash
mvn -f user-service/pom.xml -pl user-service-client -am -DskipTests install
mvn -f product-service/pom.xml clean verify
java -jar product-service/product-service-server/target/product-service-server-1.0.0-SNAPSHOT.jar --product.user-service.url=http://127.0.0.1:8081
```

默认使用内存 H2。用 W1 卖家登录后，打开 [Swagger](http://localhost:8082/swagger-ui.html)，点击 Authorize 并粘贴 Token，Swagger 会自动加上 `Bearer` 前缀。两服务使用相同的 JWT 签名配置。

通过 Nacos 联调时，移除 `--product.user-service.url`，启用 `--spring.profiles.active=nacos`。按环境设置 `NACOS_SERVER_ADDR`、`NACOS_NAMESPACE` 和 `NACOS_GROUP`，使两个服务注册到同一命名空间和分组。使用 MySQL 时启用 `mysql,nacos` 并按实际环境设置 `SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD`。在空的 `mall_product` 测试库执行 [schema.sql](product-service-server/src/main/resources/schema.sql) 完成初始化。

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

## W2 任务

1. 读 PRD，画类目/属性/商品的聚合和表。
2. 初始化 product-service，接 Nacos 和用户 token 校验。
3. 实现类目、属性、商品/SKU、上下架。
4. 实现内部 SKU 查询和扣库存。
5. 单测 + Swagger + PR。
