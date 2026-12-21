# 商品服务 Swagger 接口测试报告

| 项目 | 实测环境 |
| --- | --- |
| 测试日期 | 2026 年 12 月 17 日 |
| 服务与数据库 | `product-service`（`w2` profile，公司内网 Nacos `10.21.221.128:8848`，命名空间 `220250946451`，内存 H2 `mall_product`；依赖 `user-service` `w2` profile） |
| 测试方式 | `user-service`（`8081`）与 `product-service`（`8082`）经内网 Nacos 联调，通过 [Swagger UI](http://127.0.0.1:8082/swagger-ui.html) 的 **Try it out → Execute** 执行，并用 PowerShell 并发脚本及 `@SpringBootTest` 补充验证并发与事务回滚 |
| 接口覆盖 | **12/12 条商品与交易接口全覆盖**（含 `8081` 卖家注册与登录、鉴权拦截、异常分支及上下架后状态校验） |
| 异常与并发场景 | 未登录 `401 / 401`，类目成环 `400 / 4003`，同级类目重名 `409 / 4002`，属性重名 `409 / 409`，缺必填属性 `400 / 4004`，小数价格 `400 / 400`，库存不足与下架扣减 `409 / 4202`；10 线程抢最后 1 件库存（1 成功 / 9 拒绝）与 2 线程互设父类目（1 成功 / 1 成环拦截）均通过 |

## 启动与联调准备

在仓库根目录执行以下 PowerShell 命令，依次打包并启动 `user-service`（`8081`）与 `product-service`（`8082`）：

```powershell
# 1. 构建并安装 user-service-client，打包两个可执行 JAR
mvn -B -ntp -f user-service/pom.xml -pl user-service-client -am -DskipTests install
mvn -B -ntp -f user-service/pom.xml -DskipTests package
mvn -B -ntp -f product-service/pom.xml -DskipTests clean package

# 2. 终端 1 启动 user-service（默认 w2 profile，端口 8081）
java -jar user-service/user-service-server/target/user-service-server-1.0.0-SNAPSHOT.jar --spring.cloud.nacos.discovery.ip=127.0.0.1

# 3. 终端 2 启动 product-service（默认 w2 profile，端口 8082）
java -jar product-service/product-service-server/target/product-service-server-1.0.0-SNAPSHOT.jar --spring.cloud.nacos.discovery.ip=127.0.0.1
```

验证两个服务已在内网 Nacos 注册成功（浏览器或 `Invoke-RestMethod` 访问）：

- `http://10.21.221.128:8848/nacos/v1/ns/instance/list?serviceName=user-service&namespaceId=220250946451`
- `http://10.21.221.128:8848/nacos/v1/ns/instance/list?serviceName=product-service&namespaceId=220250946451`

### 复演顺序与 Authorize 使用说明

1. 先在 `user-service` 的 [Swagger UI](http://127.0.0.1:8081/swagger-ui.html) 完成 **0a 卖家注册** 与 **0b 卖家登录**。
2. 从登录响应中复制 `data.token` 的纯字符串（**不要包含 `Bearer ` 前缀**）。
3. 打开 `product-service` 的 [Swagger UI](http://127.0.0.1:8082/swagger-ui.html)，先执行第 1 项验证未登录拦截，再点击右上角 **Authorize**，粘贴 `<SELLER_JWT>`（Swagger 会自动拼接 `Bearer <SELLER_JWT>` 请求头）。
4. 下文每个用例的 JSON 代码块均支持直接复制到 Swagger 的 **Request body** 执行；空库复演时按顺序操作，若返回的自增 ID 与示例不同，后续路径或请求体中同步替换为本轮响应 ID。

## 接口结果索引

| 用例 | 实际请求 | HTTP / 业务码 | 截图 |
| --- | --- | --- | --- |
| 0a. 卖家注册（`8081`） | `POST /api/sellers/register` | `200 / 0` | [响应](swagger-screenshots/00-seller-register.png) |
| 0b. 卖家登录（`8081`） | `POST /api/accounts/login` | `200 / 0` | [响应](swagger-screenshots/00-seller-login.png) |
| 1. 未授权访问类目树 | `GET /api/categories/tree` | `401 / 401` | [输入](swagger-screenshots/01-unauthorized-request.png) · [响应](swagger-screenshots/01-unauthorized-response.png) |
| 2. Swagger Authorize 授权 | — | — | [授权弹窗](swagger-screenshots/02-authorize.png) |
| 3. 新增一级类目“服装” | `POST /api/categories` | `200 / 0` | [输入](swagger-screenshots/03-category-l1-request.png) · [响应](swagger-screenshots/03-category-l1-response.png) |
| 4. 新增二级类目“上衣” | `POST /api/categories` | `200 / 0` | [输入](swagger-screenshots/04-category-l2-request.png) · [响应](swagger-screenshots/04-category-l2-response.png) |
| 5. 新增三级类目“T恤” | `POST /api/categories` | `200 / 0` | [输入](swagger-screenshots/05-category-l3-request.png) · [响应](swagger-screenshots/05-category-l3-response.png) |
| 6. 修改类目排序 | `PUT /api/categories/3` | `200 / 0` | [输入](swagger-screenshots/06-category-update-request.png) · [响应](swagger-screenshots/06-category-update-response.png) |
| 7. 类目成环拦截 | `PUT /api/categories/1` | `400 / 4003` | [输入](swagger-screenshots/07-category-cycle-request.png) · [响应](swagger-screenshots/07-category-cycle-response.png) |
| 8. 同级类目重名拦截 | `POST /api/categories` | `409 / 4002` | [输入](swagger-screenshots/08-category-dup-request.png) · [响应](swagger-screenshots/08-category-dup-response.png) |
| 9. 查询类目树 | `GET /api/categories/tree` | `200 / 0` | [输入](swagger-screenshots/09-category-tree-request.png) · [响应](swagger-screenshots/09-category-tree-response.png) |
| 10. 新增属性模板“颜色” | `POST /api/attribute-templates` | `200 / 0` | [输入](swagger-screenshots/10-attr-color-request.png) · [响应](swagger-screenshots/10-attr-color-response.png) |
| 11. 新增属性模板“尺码” | `POST /api/attribute-templates` | `200 / 0` | [输入](swagger-screenshots/11-attr-size-request.png) · [响应](swagger-screenshots/11-attr-size-response.png) |
| 12. 新增属性模板“面料” | `POST /api/attribute-templates` | `200 / 0` | [输入](swagger-screenshots/12-attr-fabric-request.png) · [响应](swagger-screenshots/12-attr-fabric-response.png) |
| 13. 同类目属性重名拦截 | `POST /api/attribute-templates` | `409 / 409` | [输入](swagger-screenshots/13-attr-dup-request.png) · [响应](swagger-screenshots/13-attr-dup-response.png) |
| 14. 按类目查询属性模板 | `GET /api/attribute-templates?categoryId=3` | `200 / 0` | [输入](swagger-screenshots/14-attr-list-request.png) · [响应](swagger-screenshots/14-attr-list-response.png) |
| 15. 发布商品缺必填属性拦截 | `POST /api/products` | `400 / 4004` | [输入](swagger-screenshots/15-product-missing-attr-request.png) · [响应](swagger-screenshots/15-product-missing-attr-response.png) |
| 16. 发布商品小数价格拦截 | `POST /api/products` | `400 / 400` | [输入](swagger-screenshots/16-product-decimal-price-request.png) · [响应](swagger-screenshots/16-product-decimal-price-response.png) |
| 17. 发布商品（2 个 SKU） | `POST /api/products` | `200 / 0` | [输入](swagger-screenshots/17-product-create-request.png) · [响应](swagger-screenshots/17-product-create-response.png) |
| 18. 商品上架 | `PUT /api/products/1/on` | `200 / 0` | [输入](swagger-screenshots/18-product-onshelf-request.png) · [响应](swagger-screenshots/18-product-onshelf-response.png) |
| 19. 查询商品详情 | `GET /api/products/1` | `200 / 0` | [输入](swagger-screenshots/19-product-detail-request.png) · [响应](swagger-screenshots/19-product-detail-response.png) |
| 20. 商品分页筛选 | `GET /api/products/page?page=1&size=10&keyword=T%20恤&status=ON&categoryId=3` | `200 / 0` | [输入](swagger-screenshots/20-product-page-request.png) · [响应](swagger-screenshots/20-product-page-response.png) · [匹配结果](swagger-screenshots/20b-product-page-matched-response.png) |
| 21. 内部 SKU 查询 | `GET /internal/skus/1` | `200 / 0` | [输入](swagger-screenshots/21-sku-get-request.png) · [响应](swagger-screenshots/21-sku-get-response.png) |
| 22. 内部扣减库存 | `POST /internal/skus/1/deduct` | `200 / 0` | [输入](swagger-screenshots/22-sku-deduct-ok-request.png) · [响应](swagger-screenshots/22-sku-deduct-ok-response.png) |
| 23. 扣减后复查 SKU | `GET /internal/skus/1` | `200 / 0` | [输入](swagger-screenshots/23-sku-after-deduct-request.png) · [响应](swagger-screenshots/23-sku-after-deduct-response.png) |
| 24. 库存不足拦截 | `POST /internal/skus/1/deduct` | `409 / 4202` | [输入](swagger-screenshots/24-sku-deduct-empty-request.png) · [响应](swagger-screenshots/24-sku-deduct-empty-response.png) |
| 25. 商品下架 | `PUT /api/products/1/off` | `200 / 0` | [输入](swagger-screenshots/25-product-offshelf-request.png) · [响应](swagger-screenshots/25-product-offshelf-response.png) |
| 26. 下架后分页筛选 | `GET /api/products/page?page=1&size=10&status=OFF` | `200 / 0` | [输入](swagger-screenshots/26-product-page-off-request.png) · [响应](swagger-screenshots/26-product-page-off-response.png) |
| 27. 下架商品扣减拦截 | `POST /internal/skus/2/deduct` | `409 / 4202` | [输入](swagger-screenshots/27-sku-deduct-offshelf-request.png) · [响应](swagger-screenshots/27-sku-deduct-offshelf-response.png) |

## Swagger 输入与响应

### 0a. 卖家注册（`8081`）

在 `user-service`（`http://127.0.0.1:8081/swagger-ui.html`）执行 `POST /api/sellers/register`，返回 `200 / 0`，生成 `sellerId=1`、`accountId=1`、`status=1`。

```json
{
  "account": "demo_seller",
  "password": "TrainDemo123",
  "name": "演示卖家",
  "phone": "13800000188",
  "shopName": "演示店铺"
}
```

![卖家注册响应](swagger-screenshots/00-seller-register.png)

### 0b. 卖家登录（`8081`）

在 `user-service` 执行 `POST /api/accounts/login`，返回 `200 / 0`，响应包含 `accountId=1`、`userId=1`、`role="SELLER"` 与 `data.token`（记为 `<SELLER_JWT>`）。

```json
{
  "account": "demo_seller",
  "password": "TrainDemo123"
}
```

![卖家登录响应](swagger-screenshots/00-seller-login.png)

### 1. 未授权访问类目树

在未配置 `product-service` Swagger **Authorize** 时执行 `GET /api/categories/tree`，被 `TokenInterceptor` 拦截，返回 `401 / 401`（“未登录或登录已过期”）。

![未授权访问输入](swagger-screenshots/01-unauthorized-request.png)

![未授权访问响应](swagger-screenshots/01-unauthorized-response.png)

### 2. Swagger Authorize 授权

点击右上角 **Authorize**，在 `bearerAuth` 输入框填入上一步登录获取的 `<SELLER_JWT>`（不含 `Bearer ` 前缀），点击 **Authorize** 完成授权。

![Swagger Authorize 授权](swagger-screenshots/02-authorize.png)

### 3. 新增一级类目“服装”

`POST /api/categories` 返回 `200 / 0`，`id=1`、`parentId=0`、`level=1`、`sort=1`、`status=1`。

```json
{
  "parentId": 0,
  "name": "服装",
  "sort": 1,
  "status": 1
}
```

![新增一级类目输入](swagger-screenshots/03-category-l1-request.png)

![新增一级类目响应](swagger-screenshots/03-category-l1-response.png)

### 4. 新增二级类目“上衣”

`POST /api/categories` 返回 `200 / 0`，`id=2`、`parentId=1`、`level=2`。

```json
{
  "parentId": 1,
  "name": "上衣",
  "sort": 1,
  "status": 1
}
```

![新增二级类目输入](swagger-screenshots/04-category-l2-request.png)

![新增二级类目响应](swagger-screenshots/04-category-l2-response.png)

### 5. 新增三级类目“T恤”

`POST /api/categories` 返回 `200 / 0`，`id=3`、`parentId=2`、`level=3`。

```json
{
  "parentId": 2,
  "name": "T恤",
  "sort": 1,
  "status": 1
}
```

![新增三级类目输入](swagger-screenshots/05-category-l3-request.png)

![新增三级类目响应](swagger-screenshots/05-category-l3-response.png)

### 6. 修改类目排序

`PUT /api/categories/3`（路径参数 `id=3`）返回 `200 / 0`，排序更新为 `sort=10`，保留原名称与父级关系。

```json
{
  "sort": 10
}
```

![修改类目排序输入](swagger-screenshots/06-category-update-request.png)

![修改类目排序响应](swagger-screenshots/06-category-update-response.png)

### 7. 类目成环拦截

`PUT /api/categories/1`（路径参数 `id=1`）尝试将“服装”的父类目修改为其子孙“T恤”（`parentId=3`），返回 `400 / 4003`（“类目不能成环”）。

```json
{
  "parentId": 3
}
```

![类目成环拦截输入](swagger-screenshots/07-category-cycle-request.png)

![类目成环拦截响应](swagger-screenshots/07-category-cycle-response.png)

### 8. 同级类目重名拦截

`POST /api/categories` 尝试在 `parentId=1` 下再新增同名“上衣”，返回 `409 / 4002`（“同级类目重名”）。

```json
{
  "parentId": 1,
  "name": "上衣",
  "sort": 2,
  "status": 1
}
```

![同级类目重名拦截输入](swagger-screenshots/08-category-dup-request.png)

![同级类目重名拦截响应](swagger-screenshots/08-category-dup-response.png)

### 9. 查询类目树

`GET /api/categories/tree` 返回 `200 / 0`，完整呈现 `服装(level=1) → 上衣(level=2) → T恤(level=3, sort=10)` 三级嵌套树。

![查询类目树输入](swagger-screenshots/09-category-tree-request.png)

![查询类目树响应](swagger-screenshots/09-category-tree-response.png)

### 10. 新增属性模板“颜色”

`POST /api/attribute-templates` 为 `categoryId=3` 新增必填规格属性“颜色”，返回 `200 / 0`。

```json
{
  "categoryId": 3,
  "name": "颜色",
  "options": ["白色", "黑色"],
  "skuDimension": true,
  "required": true
}
```

![新增属性颜色输入](swagger-screenshots/10-attr-color-request.png)

![新增属性颜色响应](swagger-screenshots/10-attr-color-response.png)

### 11. 新增属性模板“尺码”

`POST /api/attribute-templates` 为 `categoryId=3` 新增必填规格属性“尺码”，返回 `200 / 0`。

```json
{
  "categoryId": 3,
  "name": "尺码",
  "options": ["M", "L"],
  "skuDimension": true,
  "required": true
}
```

![新增属性尺码输入](swagger-screenshots/11-attr-size-request.png)

![新增属性尺码响应](swagger-screenshots/11-attr-size-response.png)

### 12. 新增属性模板“面料”

`POST /api/attribute-templates` 为 `categoryId=3` 新增非必填属性“面料”，返回 `200 / 0`。

```json
{
  "categoryId": 3,
  "name": "面料",
  "options": ["纯棉", "涤纶"],
  "skuDimension": false,
  "required": false
}
```

![新增属性面料输入](swagger-screenshots/12-attr-fabric-request.png)

![新增属性面料响应](swagger-screenshots/12-attr-fabric-response.png)

### 13. 同类目属性重名拦截

`POST /api/attribute-templates` 尝试在 `categoryId=3` 下重复新增“颜色”，返回 `409 / 409`（“资源冲突”）。

```json
{
  "categoryId": 3,
  "name": "颜色",
  "options": ["白色"],
  "skuDimension": true,
  "required": true
}
```

![属性重名拦截输入](swagger-screenshots/13-attr-dup-request.png)

![属性重名拦截响应](swagger-screenshots/13-attr-dup-response.png)

### 14. 按类目查询属性模板

`GET /api/attribute-templates?categoryId=3`（查询参数 `categoryId=3`）返回 `200 / 0`，准确返回 3 条模板及其 `required`、`skuDimension` 和 `options`。

![按类目查询属性模板输入](swagger-screenshots/14-attr-list-request.png)

![按类目查询属性模板响应](swagger-screenshots/14-attr-list-response.png)

### 15. 发布商品缺必填属性拦截

`POST /api/products` 漏传必填属性“颜色”，返回 `400 / 4004`（“必填属性缺失”），商品与 SKU 均未落库。

```json
{
  "name": "纯棉短袖 T 恤",
  "categoryId": 3,
  "attributes": {
    "尺码": "M、L"
  },
  "skus": [
    {
      "spec": "白色 M 码",
      "price": 9900,
      "stock": 1
    }
  ]
}
```

![缺必填属性拦截输入](swagger-screenshots/15-product-missing-attr-request.png)

![缺必填属性拦截响应](swagger-screenshots/15-product-missing-attr-response.png)

### 16. 发布商品小数价格拦截

`POST /api/products` 提交小数单价 `price: 99.5`，由 `StrictLongDeserializer` 在反序列化阶段直接拒绝，返回 `400 / 400`。

```json
{
  "name": "纯棉短袖 T 恤",
  "categoryId": 3,
  "attributes": {
    "颜色": "白色、黑色",
    "尺码": "M、L"
  },
  "skus": [
    {
      "spec": "白色 M 码",
      "price": 99.5,
      "stock": 1
    }
  ]
}
```

![小数价格拦截输入](swagger-screenshots/16-product-decimal-price-request.png)

![小数价格拦截响应](swagger-screenshots/16-product-decimal-price-response.png)

### 17. 发布商品（2 个 SKU）

`POST /api/products` 真实经内网 Nacos + OpenFeign 调用 `user-service` 校验当前卖家启用状态通过后，在同一事务写入商品与 2 个 SKU，返回 `200 / 0`（`id=1`、`status="DRAFT"`、`sku1=1`、`sku2=2`）。

```json
{
  "name": "纯棉短袖 T 恤",
  "categoryId": 3,
  "attributes": {
    "颜色": "白色、黑色",
    "尺码": "M、L",
    "面料": "纯棉"
  },
  "skus": [
    {
      "spec": "白色 M 码",
      "price": 9900,
      "stock": 1
    },
    {
      "spec": "黑色 L 码",
      "price": 9900,
      "stock": 10
    }
  ]
}
```

![发布商品输入](swagger-screenshots/17-product-create-request.png)

![发布商品响应](swagger-screenshots/17-product-create-response.png)

### 18. 商品上架

`PUT /api/products/1/on`（路径参数 `id=1`）经卖家状态校验与类目/必填属性/可用规格复检通过后，将商品状态变更为 `ON`，返回 `200 / 0`。

![商品上架输入](swagger-screenshots/18-product-onshelf-request.png)

![商品上架响应](swagger-screenshots/18-product-onshelf-response.png)

### 19. 查询商品详情

`GET /api/products/1`（路径参数 `id=1`）返回 `200 / 0`，展示 `status="ON"`、商品属性以及全部 2 个 SKU 明细。

![查询商品详情输入](swagger-screenshots/19-product-detail-request.png)

![查询商品详情响应](swagger-screenshots/19-product-detail-response.png)

### 20. 商品分页筛选

`GET /api/products/page?page=1&size=10&keyword=T%20恤&status=ON&categoryId=3`（查询参数 `page=1`、`size=10`、`keyword=T 恤`、`status=ON`、`categoryId=3`）返回 `200 / 0`，`total=1`，返回已上架商品及 2 个 SKU。

![商品分页筛选输入](swagger-screenshots/20-product-page-request.png)

![商品分页筛选响应](swagger-screenshots/20-product-page-response.png)

![商品分页筛选匹配结果](swagger-screenshots/20b-product-page-matched-response.png)

### 21. 内部 SKU 查询

`GET /internal/skus/1`（路径参数 `skuId=1`）返回 `200 / 0`，返回 `productId=1`、`spec="白色 M 码"`、`price=9900`、`stock=1`、`status=1`。

![内部 SKU 查询输入](swagger-screenshots/21-sku-get-request.png)

![内部 SKU 查询响应](swagger-screenshots/21-sku-get-response.png)

### 22. 内部扣减库存

`POST /internal/skus/1/deduct`（路径参数 `skuId=1`）扣减 1 件，返回 `200 / 0`、`data=true`。

```json
{
  "quantity": 1
}
```

![内部扣减库存输入](swagger-screenshots/22-sku-deduct-ok-request.png)

![内部扣减库存响应](swagger-screenshots/22-sku-deduct-ok-response.png)

### 23. 扣减后复查 SKU

再次执行 `GET /internal/skus/1`（路径参数 `skuId=1`），返回 `200 / 0`，确认剩余库存精准变为 `stock=0`。

![扣减后复查输入](swagger-screenshots/23-sku-after-deduct-request.png)

![扣减后复查响应](swagger-screenshots/23-sku-after-deduct-response.png)

### 24. 库存不足拦截

对 `stock=0` 的规格再次执行 `POST /internal/skus/1/deduct`（`{"quantity":1}`），条件更新影响 0 行，返回 `409 / 4202`（“库存不足”）。

```json
{
  "quantity": 1
}
```

![库存不足拦截输入](swagger-screenshots/24-sku-deduct-empty-request.png)

![库存不足拦截响应](swagger-screenshots/24-sku-deduct-empty-response.png)

### 25. 商品下架

`PUT /api/products/1/off`（路径参数 `id=1`）将商品状态变更为 `OFF`，返回 `200 / 0`。

![商品下架输入](swagger-screenshots/25-product-offshelf-request.png)

![商品下架响应](swagger-screenshots/25-product-offshelf-response.png)

### 26. 下架后分页筛选

`GET /api/products/page?page=1&size=10&status=OFF` 返回 `200 / 0`，可查到已下架商品；按 `status=ON` 查询则不再包含该商品。

![下架后分页筛选输入](swagger-screenshots/26-product-page-off-request.png)

![下架后分页筛选响应](swagger-screenshots/26-product-page-off-response.png)

### 27. 下架商品扣减拦截

商品下架后，对其仍有库存（`stock=10`）的规格执行 `POST /internal/skus/2/deduct`（`{"quantity":1}`），仓储锁定商品行并识别商品状态非 `ON`，拒绝扣减并返回 `409 / 4202`（“库存不足”）。

```json
{
  "quantity": 1
}
```

![下架商品扣减拦截输入](swagger-screenshots/27-sku-deduct-offshelf-request.png)

![下架商品扣减拦截响应](swagger-screenshots/27-sku-deduct-offshelf-response.png)

---

## 专项测试与向导师现场演示指南

**为什么必须单独做专项测试？**

1. **Swagger UI 是单次人工点击请求，无法构造真并发竞态**：在 Swagger 中连续点两次无法模拟 10 个线程同一毫秒抢购最后 1 件库存，也无法同时触发两个线程对类目 `A` 和 `B` 互相设父级的并发死锁/成环窗口。
2. **第 2 条 SKU 落库失败回滚无法仅靠正常 Swagger 参数构造**：入口 `@Valid` 与 `StrictLongDeserializer` 会在进入事务前拦截非法参数，因此需要通过 `@SpringBootTest` 写入超长规格描述触发第 2 条 SKU 的数据库约束异常，才能真实证明 SPU 与第 1 条 SKU 已同事务回滚。

> **向导师现场演示时的推荐截图清单**：
> 1. **终端并发输出截图**：PowerShell 10 线程抢购输出（`success=1, stockNotEnough(4202)=9`）与 2 线程互设父类目输出（1 个 `200` + 1 个 `400 / 4003`）。
> 2. **Swagger UI 复查截图**：并发抢购后在 Swagger 执行 `GET /internal/skus/{skuId}` 看到 `stock=0`，执行 `GET /api/categories/tree` 看到树结构无环。
> 3. **Nacos 控制台 / 接口截图**：展示 `10.21.221.128:8848` 命名空间 `220250946451` 下 `user-service` 与 `product-service` 在线实例列表。
> 4. **JUnit 全绿测试报告截图**：`mvn -B -ntp -f product-service/pom.xml clean test` 全部 196 个用例通过的输出。

![专项并发、事务回滚与 Nacos 联调验证总览](swagger-screenshots/28-special-verification.png)

### 专项 1：10 线程并发抢最后 1 件库存（防超卖）

**(a) JUnit 自动化验证命令**（`product-service-server` 单独跑集成测试须带 `-am`）：

```powershell
mvn -B -ntp -f product-service/pom.xml -pl product-service-server -am "-Dtest=W2ProductIntegrationTest#concurrentDeductOnLastStockAllowsExactlyOneSuccessAndLeavesZeroStock" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

**(b) 针对运行中 `:8082` 服务的 PowerShell 5.1 实测脚本**：

先准备 1 个已上架且仅 1 件库存的新规格（或记下目标 `skuId`），替换 `$skuId` 和 `$token`（填 `<SELLER_JWT>`）后执行：

```powershell
$skuId = 3
$token = "<SELLER_JWT>"
$baseUrl = "http://127.0.0.1:8082"
$threads = 10
Add-Type -AssemblyName System.Net.Http
$gate = New-Object System.Threading.ManualResetEvent($false)
$ready = New-Object System.Threading.CountdownEvent($threads)
$pool = [runspacefactory]::CreateRunspacePool(1, $threads)
$pool.Open()
$jobs = 1..$threads | ForEach-Object {
    $ps = [powershell]::Create()
    $ps.RunspacePool = $pool
    [void]$ps.AddScript({
        param($idx, $url, $tok, $g, $r)
        Add-Type -AssemblyName System.Net.Http
        $client = New-Object System.Net.Http.HttpClient
        $client.DefaultRequestHeaders.Authorization = New-Object System.Net.Http.Headers.AuthenticationHeaderValue("Bearer", $tok)
        $body = New-Object System.Net.Http.StringContent('{"quantity":1}', [System.Text.Encoding]::UTF8, "application/json")
        [void]$r.Signal(); [void]$g.WaitOne()
        $resp = $client.PostAsync($url, $body).GetAwaiter().GetResult()
        $json = ($resp.Content.ReadAsStringAsync().GetAwaiter().GetResult()) | ConvertFrom-Json
        $client.Dispose()
        [PSCustomObject]@{ Thread = $idx; HttpStatus = [int]$resp.StatusCode; Code = $json.code; Data = $json.data; Message = $json.message }
    }).AddArgument($_).AddArgument("$baseUrl/internal/skus/$skuId/deduct").AddArgument($token).AddArgument($gate).AddArgument($ready)
    [PSCustomObject]@{ Pipe = $ps; Handle = $ps.BeginInvoke() }
}
[void]$ready.Wait(10000); [void]$gate.Set()
$results = $jobs | ForEach-Object { $_.Pipe.EndInvoke($_.Handle); $_.Pipe.Dispose() }
$pool.Close(); $pool.Dispose(); $gate.Dispose(); $ready.Dispose()
$results | Format-Table -AutoSize
$ok = @($results | Where-Object { $_.HttpStatus -eq 200 -and $_.Code -eq 0 -and $_.Data -eq $true }).Count
$conflict = @($results | Where-Object { $_.HttpStatus -eq 409 -and $_.Code -eq 4202 }).Count
Write-Output "Summary: success=$ok, stockNotEnough(4202)=$conflict, total=$($results.Count)"
```

**实测结果**：
- 对 `并发抢购测试T恤`（`productId=2`、`skuId=3`、`spec="并发抢购M码"`、`price=9900`、`stock=1`）同时发起 10 线程扣减：
  - **Thread 6**：HTTP `200`，`code=0`，`data=true`，`message="success"`（恰好 1 次成功，对应上方实测截图）。
  - **Threads 1–5、7–10**：HTTP `409`，`code=4202`，`message="库存不足"`（恰好 9 次被拒绝）。
- 随后调用 `GET /internal/skus/3`：返回 `HTTP 200`，`stock=0`（绝不超卖、绝不为负）。

### 专项 2：2 线程并发跨父级修改类目（防成环）

**(a) JUnit 自动化验证命令**：

```powershell
mvn -B -ntp -f product-service/pom.xml -pl product-service-server -am "-Dtest=W2ProductIntegrationTest#concurrentCrossParentUpdatesPreventCategoryCycle" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

**(b) 针对运行中 `:8082` 服务的 PowerShell 5.1 实测脚本**：

先创建两个顶级类目（记下 `$idA` 与 `$idB`），替换变量后同时发起 `A → B` 与 `B → A` 移动：

```powershell
$idA = 4
$idB = 5
$token = "<SELLER_JWT>"
$baseUrl = "http://127.0.0.1:8082"
Add-Type -AssemblyName System.Net.Http
$gate = New-Object System.Threading.ManualResetEvent($false)
$ready = New-Object System.Threading.CountdownEvent(2)
$pool = [runspacefactory]::CreateRunspacePool(1, 2)
$pool.Open()
$jobs = @(@($idA, $idB), @($idB, $idA)) | ForEach-Object {
    $ps = [powershell]::Create()
    $ps.RunspacePool = $pool
    [void]$ps.AddScript({
        param($targetId, $parentId, $urlBase, $tok, $g, $r)
        Add-Type -AssemblyName System.Net.Http
        $client = New-Object System.Net.Http.HttpClient
        $client.DefaultRequestHeaders.Authorization = New-Object System.Net.Http.Headers.AuthenticationHeaderValue("Bearer", $tok)
        $body = New-Object System.Net.Http.StringContent("{`"parentId`":$parentId}", [System.Text.Encoding]::UTF8, "application/json")
        [void]$r.Signal(); [void]$g.WaitOne()
        $resp = $client.PutAsync("$urlBase/api/categories/$targetId", $body).GetAwaiter().GetResult()
        $json = ($resp.Content.ReadAsStringAsync().GetAwaiter().GetResult()) | ConvertFrom-Json
        $client.Dispose()
        [PSCustomObject]@{ Target = $targetId; NewParent = $parentId; HttpStatus = [int]$resp.StatusCode; Code = $json.code; Message = $json.message }
    }).AddArgument($_[0]).AddArgument($_[1]).AddArgument($baseUrl).AddArgument($token).AddArgument($gate).AddArgument($ready)
    [PSCustomObject]@{ Pipe = $ps; Handle = $ps.BeginInvoke() }
}
[void]$ready.Wait(10000); [void]$gate.Set()
$results = $jobs | ForEach-Object { $_.Pipe.EndInvoke($_.Handle); $_.Pipe.Dispose() }
$pool.Close(); $pool.Dispose(); $gate.Dispose(); $ready.Dispose()
$results | Format-Table -AutoSize
```

**实测结果**：
- 对顶级类目 `并发测试A`（`id=4`）与 `并发测试B`（`id=5`）同时执行 `4 → 5` 与 `5 → 4`：
  - `PUT /api/categories/4`（`parentId=5`）：HTTP `200`，`code=0`，`message="success"`。
  - `PUT /api/categories/5`（`parentId=4`）：经 `CategoryRepository.findAllForUpdate()` 按主键升序加锁后读取到最新父链，识别成环并拒绝，返回 HTTP `400`，`code=4003`，`message="类目不能成环"`。
- 随后调用 `GET /api/categories/tree`：返回无环树结构，`id=5`（`parentId=0, level=1`）下挂接 `id=4`（`parentId=5, level=2`）。

### 专项 3：第 2 条 SKU 落库失败整单事务回滚

**为什么需要 `@SpringBootTest` 验证**：Swagger 页面上正常提交的合法请求无法在写入 SPU 与第 1 条 SKU 后精准触发第 2 条 SKU 落库异常；集成测试 `secondSkuInsertFailureRollsBackProductAndFirstSku` 构造包含 2 个 SKU 的发布请求，其中第 2 个 SKU 的 `spec` 设为 129 字符（超过表结构 `VARCHAR(128)`），在插入第 2 个 SKU 时触发数据库异常，验证 `@Transactional` 事务将已插入的 `product` 行与第 1 条 `sku` 行一并回滚（`product=0, sku=0`），且修正 `spec` 后重发成功（`product=1, sku=2`）。

**JUnit 自动化验证命令**：

```powershell
mvn -B -ntp -f product-service/pom.xml -pl product-service-server -am "-Dtest=W2ProductIntegrationTest#secondSkuInsertFailureRollsBackProductAndFirstSku" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

### 专项 4：内网 Nacos 服务发现与 OpenFeign 跨服务调用验证

1. **查看注册实例（只读 HTTP 接口）**：

```powershell
Invoke-RestMethod "http://10.21.221.128:8848/nacos/v1/ns/service/list?pageNo=1&pageSize=20&namespaceId=220250946451"
Invoke-RestMethod "http://10.21.221.128:8848/nacos/v1/ns/instance/list?serviceName=user-service&namespaceId=220250946451"
Invoke-RestMethod "http://10.21.221.128:8848/nacos/v1/ns/instance/list?serviceName=product-service&namespaceId=220250946451"
```

**实测结果**：
- `service/list` 返回 `{"count":2,"doms":["product-service","user-service"]}`。
- `user-service` 在 `DEFAULT_GROUP` 下存在 1 个健康实例（`127.0.0.1:8081`，`healthy:true`、`enabled:true`）。
- `product-service` 在 `DEFAULT_GROUP` 下存在 1 个健康实例（`127.0.0.1:8082`，`healthy:true`、`enabled:true`）。
- 本次测试中 **17. 发布商品**、**18. 商品上架** 与 **25. 商品下架** 均未 Mock 用户服务，而是由 `product-service` 通过 `UserProxy`（OpenFeign + Nacos 服务发现 + `UserFeignConfiguration` 透传 Bearer Token）真实请求 `:8081` 的 `GET /api/sellers/account/{accountId}` 完成卖家启用校验。

2. **全量单元测试与集成测试复现命令**：

```powershell
mvn -B -ntp -f product-service/pom.xml clean test
```

实测共运行 **196 个用例**（`common` 11、`domain` 38、`application` 65、`infrastructure` 49、`infrastructure-port` 15、`server` 18），**0 失败、0 错误、0 跳过**。
