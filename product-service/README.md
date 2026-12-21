# product-service · 商品域

W2 商品域。发布、上架、下架通过 OpenFeign 查询用户域当前有效卖家。

## 启动

使用 JDK 21，在 IDEA 中分别运行 `UserServiceApplication`、`ProductServiceApplication`。
默认使用各自的 H2 内存库，重启会丢失数据。按需选择以下一种模式：

| 模式 | 用户服务（8081） | 商品服务（8082） |
| --- | --- | --- |
| 本地直连 | `local`，默认关闭发现 | 不启用 `nacos`，设置 `USER_SERVICE_URL=http://127.0.0.1:8081` |
| 本地注册发现 | `local`，设置 `LOCAL_NACOS_DISCOVERY_ENABLED=true` | Active profiles 填 `nacos`，移除固定 URL |

**[Nacos + Feign 联调指南与自动验收](docs/Nacos-Feign本地联调.md)** ·
[用户 Swagger](http://localhost:8081/swagger-ui/index.html) ·
[商品 Swagger](http://localhost:8082/swagger-ui/index.html)

## 范围

- 类目树：新增、修改、树查询；父/层级/排序/状态；防环、同级不重名。
- 属性模板：属性名、可选值、是否 SKU 维度、是否必填。
- 商品：SPU + SKU；类目、属性值、价格（分）、库存。
- 商品详情、列表、上下架。
- 内部接口：按 SKU 查询、扣库存（条件更新）。

## 依赖

- 用户服务：卖家登录、token、卖家信息。
- 数据库：mall_product。
- Nacos：本地 `nacos` profile 仅用于注册发现，不依赖远程配置中心；无网关。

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
