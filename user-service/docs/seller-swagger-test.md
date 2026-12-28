# 卖家（Seller）Swagger 接口测试流程

> 适用代码：当前 `user-service`（local 配置，端口 8081，H2 内存库）。
> 覆盖接口：卖家注册、详情、分页、修改资料、启停，以及鉴权/重复/非法参数等异常场景。

## 1. 启动服务

环境要求：JDK 21、Maven。

```bash
# 在仓库根目录执行
mvn -f user-service/pom.xml -DskipTests clean package
java -jar user-service/user-service-server/target/user-service-server-1.0.0-SNAPSHOT.jar
```

也可以直接在 IDE 中运行 `UserServiceApplication`，默认启用 `local` profile。

启动后访问：

| 地址 | 说明 |
|---|---|
| http://localhost:8081/swagger-ui.html | Swagger UI |
| http://localhost:8081/v3/api-docs | OpenAPI JSON |
| http://localhost:8081/actuator/health | 健康检查 |

> local 使用 H2 内存库，每次重启服务后数据清空、自增 ID 重新开始；重复执行流程时请使用新的 `account`、`phone`，或先重启服务并换一组测试数据。

## 2. 测试顺序总览

```mermaid
flowchart TD
    A["启动服务并打开 Swagger UI"] --> B["POST /api/sellers/register 注册卖家（免鉴权）"]
    B --> C["POST /api/accounts/login 获取 JWT"]
    C --> D["点击 Authorize，粘贴 token"]
    D --> E["GET /api/sellers/{sellerId} 查看详情"]
    E --> F["GET /api/sellers/page 分页/筛选"]
    F --> G["PUT /api/sellers/{sellerId} 修改资料"]
    G --> H["PUT /api/sellers/{sellerId}/status 启用/禁用"]
    H --> I["异常场景：409 / 400 / 404 / 401"]
```

## 3. 准备工作

1. 在 Swagger UI 页面顶部找到 **Authorize** 按钮。
2. 先不填 token，按下面的顺序调用注册和登录接口（这两个接口免鉴权）。
3. 从登录响应的 `data.token` 复制 token，点击 **Authorize**，把 token 粘贴到输入框（**不要手写 `Bearer ` 前缀**，Swagger 会自动添加），点击 **Authorize** 后再点击 **Close**。
4. 后面所有 `GET/PUT /api/sellers/**` 请求会自动携带 `Authorization: Bearer <token>`。

准备一组唯一的测试数据，例如：

- `account`: `sellerSwagger01`
- `password`: `123456`
- `name`: `李四`
- `phone`: `13800000002`
- `shopName`: `兰州优选旗舰店`

## 4. 逐步测试

### 4.1 注册卖家

- Swagger 接口：`POST /api/sellers/register`
- 鉴权：免鉴权（白名单）
- 请求体：

```json
{
  "account": "sellerSwagger01",
  "password": "123456",
  "name": "李四",
  "phone": "13800000002",
  "shopName": "兰州优选旗舰店"
}
```

- 预期：HTTP `200`，`code=0`，`data` 包含：

```json
{
  "sellerId": 1,
  "accountId": 1,
  "name": "李四",
  "phone": "138****0002",
  "shopName": "兰州优选旗舰店",
  "status": 1
}
```

- 记下返回的 `sellerId` 和 `accountId`；后续详情、修改、启停都要用到 `sellerId`。
- 异常验证：
  - 用**相同 account、不同 phone** 再注册 → HTTP `409`，`code=1001`，`message=账号已存在`。
  - 用**不同 account、相同 phone** 再注册 → HTTP `409`，`code=1012`，`message=账号或手机号已存在`。

### 4.2 登录获取 Token

- Swagger 接口：`POST /api/accounts/login`
- 鉴权：免鉴权
- 请求体：

```json
{
  "account": "sellerSwagger01",
  "password": "123456"
}
```

- 预期：HTTP `200`，`code=0`，`data.role=SELLER`，`data.accountId` 与注册返回一致，`data.token` 为 JWT。
- 将 `data.token` 填入 **Authorize**，后续接口才能通过 `TokenInterceptor` 校验。

### 4.3 查询卖家详情

- Swagger 接口：`GET /api/sellers/{sellerId}`
- 鉴权：需要 Bearer token
- 参数：`sellerId` 填注册返回的 ID，例如 `1`
- 预期：HTTP `200`，`code=0`，`data`：

```json
{
  "sellerId": 1,
  "accountId": 1,
  "name": "李四",
  "phone": "138****0002",
  "shopName": "兰州优选旗舰店",
  "status": 1
}
```

- 手机号只返回脱敏后的值。
- 异常验证：清除 Authorize 中的 token 后再次调用 → HTTP `401`，`code=401`。

### 4.4 分页查询卖家

- Swagger 接口：`GET /api/sellers/page`
- 鉴权：需要 Bearer token
- 参数：

| 参数 | 示例 | 说明 |
|---|---|---|
| page | 1 | 页码，从 1 开始 |
| size | 10 | 每页条数 |
| keyword | 李四 / 13800000002 / 兰州优选旗舰店 | 可选，模糊匹配 name / phone / shopName |
| status | 1 | 可选，1 启用 / 0 禁用 |

- 预期：HTTP `200`，`code=0`，`data` 包含 `total`、`page`、`size`、`list`；`list` 中每项字段与详情一致且手机号已脱敏；结果按 `id` 倒序。
- 验证点：
  - 只按 `keyword` 查，分别用姓名、手机号、店铺名都能命中对应卖家。
  - `status=0` 查启用卖家应返回空列表（除非已禁用）。
  - 修改 `page=2&size=1` 可验证分页元数据与排序。

### 4.5 修改卖家资料

- Swagger 接口：`PUT /api/sellers/{sellerId}`
- 鉴权：需要 Bearer token
- 请求体（`name` / `phone` / `shopName` 都是可选字段，只传需要改的）：

```json
{
  "name": "李四-已改",
  "phone": "13800000022",
  "shopName": "兰州精选旗舰店"
}
```

- 预期：HTTP `200`，`code=0`，`data` 返回更新后的字段，`phone` 仍为脱敏值（如 `138****0022`）。
- 局部更新验证：只传 `{"shopName": "只改店铺"}`，其他字段保持不变。
- 持久化验证：再调用 `GET /api/sellers/{sellerId}`，确认新值已生效。
- 注意：修改只更新 `seller` 表，不会同步 `account` 表的姓名/手机号；`GET /api/accounts/{accountId}` 仍显示注册时的账号信息（示例设计）。
- 异常验证：`PUT /api/sellers/999999999` → HTTP `404`，`code=3001`，`message=卖家不存在`。

### 4.6 启停卖家

- Swagger 接口：`PUT /api/sellers/{sellerId}/status`
- 鉴权：需要 Bearer token
- 请求体（`status` 必填）：

```json
{
  "status": 0
}
```

- 禁用卖家：`status=0` → HTTP `200`，`code=0`；再查详情 `status=0`。
- 启用卖家：`status=1` → HTTP `200`，`code=0`；再查详情 `status=1`。
- 异常验证：
  - `status=9` → HTTP `400`，`code=1008`，`message=状态值非法`。
  - 不传 `status` → HTTP `400`，参数校验失败（`code=400`）。
  - 操作不存在的卖家 → HTTP `404`，`code=3001`。

## 5. 预期结果汇总

| 步骤 | 接口 | 鉴权 | 关键输入 | 预期 HTTP | 预期业务码/关键字段 |
|---|---|---|---|---|---|
| 0 | Swagger UI | 无 | 打开页面 | 200 | 页面正常加载 |
| 1 | `POST /api/sellers/register` | 否 | 唯一 account/phone | 200 | code=0，sellerId、accountId、脱敏 phone、shopName、status=1 |
| 2 | `POST /api/sellers/register` | 否 | 重复 account | 409 | code=1001 |
| 3 | `POST /api/sellers/register` | 否 | 重复 phone | 409 | code=1012 |
| 4 | `POST /api/accounts/login` | 否 | account/password | 200 | code=0，role=SELLER，token |
| 5 | `GET /api/sellers/{sellerId}` | 是 | sellerId | 200 | code=0，脱敏字段 |
| 6 | `GET /api/sellers/{sellerId}` | 否 | 无 token | 401 | code=401 |
| 7 | `GET /api/sellers/page` | 是 | page/size/keyword/status | 200 | code=0，total/page/size/list |
| 8 | `PUT /api/sellers/{sellerId}` | 是 | 要修改的字段 | 200 | code=0，返回更新后的资料 |
| 9 | `PUT /api/sellers/999999999` | 是 | 不存在 ID | 404 | code=3001 |
| 10 | `PUT /api/sellers/{sellerId}/status` | 是 | status=0 | 200 | code=0，详情 status=0 |
| 11 | `PUT /api/sellers/{sellerId}/status` | 是 | status=1 | 200 | code=0，详情 status=1 |
| 12 | `PUT /api/sellers/{sellerId}/status` | 是 | status=9 | 400 | code=1008 |
| 13 | `PUT /api/sellers/999999999/status` | 是 | 不存在 ID | 404 | code=3001 |

## 6. 本次验证记录

2026-12-22 使用 `local` 配置启动 `user-service-server` 后验证通过：

- `GET /swagger-ui.html` → HTTP 200；`GET /v3/api-docs` → HTTP 200，包含卖家路径：
  `/api/sellers/register`、`/api/sellers/{sellerId}`、`/api/sellers/page`、`/api/sellers/{sellerId}/status`
- 注册卖家 → 200，手机号脱敏为 `138****xxxx`；重复账号 → 409/1001；重复手机号 → 409/1012
- 登录 → 200，`role=SELLER`；详情 → 200；无 token 查询 → 401
- 按店铺名（URL 编码）和按手机号分页查询均能命中；修改资料 → 200；禁用/启用后详情 `status` 分别为 0/1
- 非法状态值 9 → 400/1008；不存在的卖家 → 404/3001

## 7. 常见问题

- **一直 401**：检查 Authorize 中是否粘贴了完整 token；不要在 token 前手动加 `Bearer`；token 过期（local 为 120 分钟）后重新登录。
- **注册 409**：`account` / `phone` 全局唯一，换一组数据，或重启服务清空 H2 内存库。
- **分页 keyword 查不到**：确认 `keyword` 与姓名/手机号/店铺名匹配；用 curl 直接把中文拼进 URL 时需要 URL 编码（Swagger UI 会自动处理）。
- **启停后仍能登录**：启停只修改 `seller.status`，`account.status` 不受影响；当前示例中已登录 token 在过期前也仍然有效。
