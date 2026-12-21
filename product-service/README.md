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

默认 `spring.profiles.default: w2`，使用内存 H2 数据库 `mall_product` 并接入公司内网 Nacos（`10.21.221.128:8848`，namespace `220250946451`）；切换本地 Nacos（`127.0.0.1:8848`）可传 `--spring.profiles.active=nacos`，纯本地无 Nacos 启动可传 `--spring.cloud.nacos.discovery.enabled=false`。其余环境与启动方式见 [环境配置与启动](../tools/README.md)。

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
