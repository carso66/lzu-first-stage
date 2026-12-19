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

默认 `local` 使用内存 H2，Nacos 发现关闭，便于单测与单体启动。

### 本地 Nacos 验证（H2 + 本地注册中心）

无需训练环境或 MySQL，直接用 Docker 启动单机 Nacos：

```bash
docker run -d --name mall-nacos --restart unless-stopped \
  -p 8848:8848 -p 9848:9848 -p 9849:9849 \
  -e MODE=standalone nacos/nacos-server:v2.2.3
```

user-service 使用 `local` profile（H2），通过环境变量开启本地 Nacos 注册：

```bash
LOCAL_NACOS_DISCOVERY_ENABLED=true LOCAL_NACOS_SERVER_ADDR=127.0.0.1:8848 \
  java -jar user-service/user-service-server/target/user-service-server-1.0.0-SNAPSHOT.jar
```

product-service 使用 `nacos` profile 注册与发现；`user-service` 的本地配置注册组固定为 `LZU_LOCAL`，所以这里显式设置相同 group，并让 `USER_SERVICE_URL` 为空以走 Nacos 服务发现：

```bash
NACOS_SERVER_ADDR=127.0.0.1:8848 NACOS_GROUP=LZU_LOCAL USER_SERVICE_URL= \
  java -jar product-service/product-service-server/target/product-service-server-1.0.0-SNAPSHOT.jar \
  --spring.profiles.active=nacos
```

- Swagger UI：`http://localhost:8081/swagger-ui.html`、`http://localhost:8082/swagger-ui.html`
- Apifox 可直接导入 OpenAPI：`http://localhost:8081/v3/api-docs`、`http://localhost:8082/v3/api-docs`
- 两个文档都声明了 `bearerAuth`，在 Apifox/Authorize 中粘贴 user-service 登录返回的 Token 即可调试。

### W2 Nacos 联调

与 user-service 的 `dev` 环境共用同一注册中心，通过环境变量提供地址：

```bash
export NACOS_SERVER_ADDR=10.21.221.128:8848   # 训练环境 Nacos
export NACOS_NAMESPACE=                        # 按分配填写，默认 public
export NACOS_GROUP=LZU_DEV
# 先启动 user-service（dev），再启动商品服务（nacos）
mvn -f product-service/pom.xml -DskipTests clean package
java -jar product-service/product-service-server/target/product-service-server-1.0.0-SNAPSHOT.jar --spring.profiles.active=nacos
```

- `app.user-service.url` 留空时，Feign 通过 Nacos 服务发现调用 `user-service`；本地无 Nacos 时可 `export USER_SERVICE_URL=http://127.0.0.1:8081` 直连。
- 跨服务发布/上下架商品时，`RequestInterceptor` 会把当前请求的 `Authorization` 透传给 user-service 校验卖家启用状态。

## 范围

- 类目树：新增、修改、树查询；父/层级/排序/状态；防环、同级不重名。
- 属性模板：属性名、可选值、是否 SKU 维度、是否必填。
- 商品：SPU + SKU；类目、属性值、价格（分）、库存。
- 商品详情、列表、上下架。
- 内部接口：按 SKU 查询、扣库存（条件更新）。

## 依赖

- 用户服务：卖家登录、token、卖家信息。
- 数据库：mall_product。
- Nacos：服务发现（联调使用 `nacos` profile）。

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
