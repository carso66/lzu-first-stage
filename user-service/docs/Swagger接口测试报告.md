# 用户服务 Swagger 接口测试报告

| 项目 | 实测环境 |
| --- | --- |
| 测试日期 | 2026 年 12 月 14 日（新加坡时间） |
| 代码版本 | `44fae8d` |
| 服务与数据库 | `user-service`，`local` profile，独立 H2 内存库 `swagger_screenshot` |
| 测试方式 | 通过 [Swagger UI](http://127.0.0.1:18081/swagger-ui.html) 的 **Try it out → Execute** 执行 |
| 接口覆盖 | **16/17 个接口通过**，21 次请求及其输入、响应截图 |
| 失败场景 | 未授权查询 `401 / 401`，重复注册 `409 / 1001`，停用账号后重新登录 `403 / 1003` |
| 待验证 | `PUT /api/accounts/{accountId}/password` 的提交结果及改密后复核 |

每个用例下方的 JSON 代码块可以直接复制到 Swagger 的 **Request body**。路径参数和查询参数按文字及输入截图填写。演示账号和密码仅用于本地内存库。成功登录响应中的 JWT 已从截图裁掉。

空库复演时按下文顺序操作。若注册返回的 ID 不同，后续使用本轮响应中的 `accountId`、`buyerId` 和 `sellerId`。买家登录后把 `data.token` 粘贴到 **Authorize**，Swagger 会自动加上 `Bearer` 前缀。切换到卖家身份时，先在 **Authorize** 中移除买家的授权。短信接口使用不可用的本地短信地址触发降级，未发送真实短信。 [课程提前批准备清单](../../course/weeks/W0-入组与环境.md)

## 接口结果索引

| 用例 | 实际请求 | HTTP / 业务码 | 截图 |
| --- | --- | --- | --- |
| 1. 注册买家 | `POST /api/buyers/register` | `200 / 0` | [输入](swagger-screenshots/02-register-buyer-request.jpg) · [响应](swagger-screenshots/02-register-buyer.jpg) |
| 2. 发送短信验证码 | `POST /api/accounts/sms-code` | `200 / 0` | [输入](swagger-screenshots/01-sms-request.jpg) · [响应](swagger-screenshots/01-sms.jpg) |
| 3. 重复注册买家 | `POST /api/buyers/register` | `409 / 1001` | [输入](swagger-screenshots/03-duplicate-buyer-request.jpg) · [响应](swagger-screenshots/03-duplicate-buyer.jpg) |
| 4. 注册卖家 | `POST /api/sellers/register` | `200 / 0` | [输入](swagger-screenshots/04-register-seller-request.jpg) · [响应](swagger-screenshots/04-register-seller.jpg) |
| 5. 未授权查询账号详情 | `GET /api/accounts/1` | `401 / 401` | [输入](swagger-screenshots/05-account-unauthorized-request.jpg) · [响应](swagger-screenshots/05-account-unauthorized.jpg) |
| 6. 买家密码登录 | `POST /api/accounts/login` | `200 / 0` | [输入](swagger-screenshots/06-login-buyer-request.jpg) · [响应](swagger-screenshots/06-login-buyer.jpg) |
| 7. 授权后查询同一账号 | `GET /api/accounts/1` | `200 / 0` | [输入](swagger-screenshots/07-account-authorized-request.jpg) · [响应](swagger-screenshots/07-account-authorized.jpg) |
| 8. 创建额外账号 | `POST /api/accounts/create` | `200 / 0` | [输入](swagger-screenshots/08-create-account-request.jpg) · [响应](swagger-screenshots/08-create-account.jpg) |
| 9. 分页查询账号 | `GET /api/accounts/page?page=1&size=10` | `200 / 0` | [输入](swagger-screenshots/09-account-page-request.jpg) · [响应](swagger-screenshots/09-account-page.jpg) |
| 10. 查询买家详情 | `GET /api/buyers/1` | `200 / 0` | [输入](swagger-screenshots/10-buyer-detail-request.jpg) · [响应](swagger-screenshots/10-buyer-detail.jpg) |
| 11. 修改买家资料 | `PUT /api/buyers/1` | `200 / 0` | [输入](swagger-screenshots/11-buyer-update-request.jpg) · [响应](swagger-screenshots/11-buyer-update.jpg) |
| 12. 停用买家资料 | `PUT /api/buyers/1/status` | `200 / 0` | [输入](swagger-screenshots/12-buyer-status-request.jpg) · [响应](swagger-screenshots/12-buyer-status.jpg) |
| 13. 分页查询买家 | `GET /api/buyers/page?page=1&size=10` | `200 / 0` | [输入](swagger-screenshots/13-buyer-page-request.jpg) · [响应](swagger-screenshots/13-buyer-page.jpg) |
| 14. 卖家密码登录 | `POST /api/accounts/login` | `200 / 0` | [输入](swagger-screenshots/13a-login-seller-request.jpg) · [响应](swagger-screenshots/13a-login-seller.jpg) |
| 15. 查询卖家详情 | `GET /api/sellers/1` | `200 / 0` | [输入](swagger-screenshots/14-seller-detail-request.jpg) · [响应](swagger-screenshots/14-seller-detail.jpg) |
| 16. 修改卖家资料 | `PUT /api/sellers/1` | `200 / 0` | [输入](swagger-screenshots/15-seller-update-request.jpg) · [响应](swagger-screenshots/15-seller-update.jpg) |
| 17. 停用卖家资料 | `PUT /api/sellers/1/status` | `200 / 0` | [输入](swagger-screenshots/16-seller-status-request.jpg) · [响应](swagger-screenshots/16-seller-status.jpg) |
| 18. 分页查询卖家 | `GET /api/sellers/page?page=1&size=10` | `200 / 0` | [输入](swagger-screenshots/17-seller-page-request.jpg) · [响应](swagger-screenshots/17-seller-page.jpg) |
| 19. 停用卖家登录账号 | `PUT /api/accounts/2/status` | `200 / 0` | [输入](swagger-screenshots/18-account-status-request.jpg) · [响应](swagger-screenshots/18-account-status.jpg) |
| 20. 回读停用后的账号 | `GET /api/accounts/2` | `200 / 0` | [输入](swagger-screenshots/19-account-disabled-readback-request.jpg) · [响应](swagger-screenshots/19-account-disabled-readback.jpg) |
| 21. 停用后重新登录 | `POST /api/accounts/login` | `403 / 1003` | [输入](swagger-screenshots/20-account-disabled-login-request.jpg) · [响应](swagger-screenshots/20-account-disabled-login.jpg) |
| 22. 修改密码 | `PUT /api/accounts/1/password` | 待提交 | [表单](swagger-screenshots/21-change-password-request.jpg) |

## Swagger 输入与响应

### 1. 注册买家

`POST /api/buyers/register` 返回 `200 / 0`。返回 `buyerId=1`、`accountId=1`、`status=1`。

```json
{
  "account": "demo_buyer",
  "password": "TrainDemo123",
  "name": "演示买家",
  "phone": "13800000171"
}
```

![注册买家的 Swagger 输入](swagger-screenshots/02-register-buyer-request.jpg)

![注册买家的 Swagger 响应](swagger-screenshots/02-register-buyer.jpg)

### 2. 发送短信验证码

`POST /api/accounts/sms-code` 返回 `200 / 0`。本地降级返回 `data.code="123456"`。

```json
{
  "phone": "13800000171"
}
```

![发送短信验证码的 Swagger 输入](swagger-screenshots/01-sms-request.jpg)

![发送短信验证码的 Swagger 响应](swagger-screenshots/01-sms.jpg)

### 3. 重复注册买家

`POST /api/buyers/register` 返回 `409 / 1001`。重复提交第 1 项的注册请求，返回“账号已存在”。

```json
{
  "account": "demo_buyer",
  "password": "TrainDemo123",
  "name": "演示买家",
  "phone": "13800000171"
}
```

![重复注册买家的 Swagger 输入](swagger-screenshots/03-duplicate-buyer-request.jpg)

![重复注册买家的 Swagger 响应](swagger-screenshots/03-duplicate-buyer.jpg)

### 4. 注册卖家

`POST /api/sellers/register` 返回 `200 / 0`。返回 `sellerId=1`、`accountId=2`、`status=1`。

```json
{
  "account": "demo_seller",
  "password": "TrainDemo123",
  "name": "演示卖家",
  "phone": "13800000172",
  "shopName": "演示店铺"
}
```

![注册卖家的 Swagger 输入](swagger-screenshots/04-register-seller-request.jpg)

![注册卖家的 Swagger 响应](swagger-screenshots/04-register-seller.jpg)

### 5. 未授权查询账号详情

`GET /api/accounts/1` 返回 `401 / 401`。清空 Swagger 的 **Authorize** 后查询，返回“未登录或登录已过期”。

表单参数为 `accountId=1`。

![未授权查询账号详情的 Swagger 输入](swagger-screenshots/05-account-unauthorized-request.jpg)

![未授权查询账号详情的 Swagger 响应](swagger-screenshots/05-account-unauthorized.jpg)

### 6. 买家密码登录

`POST /api/accounts/login` 返回 `200 / 0`。提交 `demo_buyer` 及演示密码，返回 `accountId=1`、`role=BUYER` 和 JWT。截图裁去 JWT 所在区域。

```json
{
  "account": "demo_buyer",
  "password": "TrainDemo123"
}
```

![买家密码登录的 Swagger 输入](swagger-screenshots/06-login-buyer-request.jpg)

![买家密码登录的 Swagger 响应](swagger-screenshots/06-login-buyer.jpg)

### 7. 授权后查询同一账号

`GET /api/accounts/1` 返回 `200 / 0`。在 **Authorize** 中粘贴买家 JWT，再次查询，返回 `demo_buyer`、`role=BUYER`、`status=1`。

表单参数为 `accountId=1`。

![授权后查询同一账号的 Swagger 输入](swagger-screenshots/07-account-authorized-request.jpg)

![授权后查询同一账号的 Swagger 响应](swagger-screenshots/07-account-authorized.jpg)

### 8. 创建额外账号

`POST /api/accounts/create` 返回 `200 / 0`。使用买家 JWT，提交额外账号创建请求，返回 `demo_extra`、`accountId=3`。

```json
{
  "account": "demo_extra",
  "password": "TrainDemo123",
  "name": "演示附加账号",
  "phone": "13800000173",
  "role": "BUYER"
}
```

![创建额外账号的 Swagger 输入](swagger-screenshots/08-create-account-request.jpg)

![创建额外账号的 Swagger 响应](swagger-screenshots/08-create-account.jpg)

### 9. 分页查询账号

`GET /api/accounts/page?page=1&size=10` 返回 `200 / 0`。使用买家 JWT，`total=3`，包含 `demo_extra`、`demo_seller`、`demo_buyer`。

表单参数为 `page=1`、`size=10`。

![分页查询账号的 Swagger 输入](swagger-screenshots/09-account-page-request.jpg)

![分页查询账号的 Swagger 响应](swagger-screenshots/09-account-page.jpg)

### 10. 查询买家详情

`GET /api/buyers/1` 返回 `200 / 0`。使用买家 JWT，返回“演示买家”、`cooperationStatus=1`、`status=1`。

表单参数为 `buyerId=1`。

![查询买家详情的 Swagger 输入](swagger-screenshots/10-buyer-detail-request.jpg)

![查询买家详情的 Swagger 响应](swagger-screenshots/10-buyer-detail.jpg)

### 11. 修改买家资料

`PUT /api/buyers/1` 返回 `200 / 0`。使用买家 JWT，提交 `{"name":"演示买家已更新","cooperationStatus":2}`，响应回显更新后的字段。

表单参数为 `buyerId=1`。

```json
{
  "name": "演示买家已更新",
  "cooperationStatus": 2
}
```

![修改买家资料的 Swagger 输入](swagger-screenshots/11-buyer-update-request.jpg)

![修改买家资料的 Swagger 响应](swagger-screenshots/11-buyer-update.jpg)

### 12. 停用买家资料

`PUT /api/buyers/1/status` 返回 `200 / 0`。使用买家 JWT，提交 `{"status":0}`，返回 `success`。

表单参数为 `buyerId=1`。

```json
{
  "status": 0
}
```

![停用买家资料的 Swagger 输入](swagger-screenshots/12-buyer-status-request.jpg)

![停用买家资料的 Swagger 响应](swagger-screenshots/12-buyer-status.jpg)

### 13. 分页查询买家

`GET /api/buyers/page?page=1&size=10` 返回 `200 / 0`。使用买家 JWT，回读到新姓名、`cooperationStatus=2` 和 `status=0`。

表单参数为 `page=1`、`size=10`。

![分页查询买家的 Swagger 输入](swagger-screenshots/13-buyer-page-request.jpg)

![分页查询买家的 Swagger 响应](swagger-screenshots/13-buyer-page.jpg)

### 14. 卖家密码登录

`POST /api/accounts/login` 返回 `200 / 0`。登录成功后，在 Swagger 的 **Authorize** 里移除买家 JWT，再填入本次卖家登录返回的 `data.token`。截图裁去 JWT 所在区域。

```json
{
  "account": "demo_seller",
  "password": "TrainDemo123"
}
```

![卖家密码登录的 Swagger 输入](swagger-screenshots/13a-login-seller-request.jpg)

![卖家密码登录的 Swagger 响应](swagger-screenshots/13a-login-seller.jpg)

### 15. 查询卖家详情

`GET /api/sellers/1` 返回 `200 / 0`。使用卖家 JWT，查询返回“演示店铺”、`status=1`。

表单参数为 `sellerId=1`。

![查询卖家详情的 Swagger 输入](swagger-screenshots/14-seller-detail-request.jpg)

![查询卖家详情的 Swagger 响应](swagger-screenshots/14-seller-detail.jpg)

### 16. 修改卖家资料

`PUT /api/sellers/1` 返回 `200 / 0`。使用卖家 JWT，提交 `{"name":"演示卖家已更新","shopName":"演示店铺已更新"}`，响应回显更新后的字段。

表单参数为 `sellerId=1`。

```json
{
  "name": "演示卖家已更新",
  "shopName": "演示店铺已更新"
}
```

![修改卖家资料的 Swagger 输入](swagger-screenshots/15-seller-update-request.jpg)

![修改卖家资料的 Swagger 响应](swagger-screenshots/15-seller-update.jpg)

### 17. 停用卖家资料

`PUT /api/sellers/1/status` 返回 `200 / 0`。使用卖家 JWT，提交 `{"status":0}`，返回 `success`。

表单参数为 `sellerId=1`。

```json
{
  "status": 0
}
```

![停用卖家资料的 Swagger 输入](swagger-screenshots/16-seller-status-request.jpg)

![停用卖家资料的 Swagger 响应](swagger-screenshots/16-seller-status.jpg)

### 18. 分页查询卖家

`GET /api/sellers/page?page=1&size=10` 返回 `200 / 0`。使用卖家 JWT，回读到新姓名、新店铺名和 `status=0`。

表单参数为 `page=1`、`size=10`。

![分页查询卖家的 Swagger 输入](swagger-screenshots/17-seller-page-request.jpg)

![分页查询卖家的 Swagger 响应](swagger-screenshots/17-seller-page.jpg)

### 19. 停用卖家登录账号

`PUT /api/accounts/2/status` 返回 `200 / 0`。使用卖家 JWT 操作本人账号，提交 `{"status":0}`，返回 `success`。

表单参数为 `accountId=2`。

```json
{
  "status": 0
}
```

![停用卖家登录账号的 Swagger 输入](swagger-screenshots/18-account-status-request.jpg)

![停用卖家登录账号的 Swagger 响应](swagger-screenshots/18-account-status.jpg)

### 20. 回读停用后的账号

`GET /api/accounts/2` 返回 `200 / 0`。使用卖家停用前签发的 JWT，查到 `demo_seller` 的 `status=0`。

表单参数为 `accountId=2`。

![回读停用后的账号的 Swagger 输入](swagger-screenshots/19-account-disabled-readback-request.jpg)

![回读停用后的账号的 Swagger 响应](swagger-screenshots/19-account-disabled-readback.jpg)

### 21. 停用后重新登录

`POST /api/accounts/login` 返回 `403 / 1003`。用 `demo_seller` 和原演示密码再次登录，返回“账号已禁用”。

```json
{
  "account": "demo_seller",
  "password": "TrainDemo123"
}
```

![停用后重新登录的 Swagger 输入](swagger-screenshots/20-account-disabled-login-request.jpg)

![停用后重新登录的 Swagger 响应](swagger-screenshots/20-account-disabled-login.jpg)

### 22. 修改密码（待提交）

在 **Authorize** 切回 `demo_buyer` 登录时取得的 JWT。请求为 `PUT /api/accounts/1/password`，表单参数为 `accountId=1`。下方是针对本轮演示账号可直接粘贴的 JSON。

```json
{
  "oldPassword": "TrainDemo123",
  "newPassword": "TrainDemo456"
}
```

![修改密码的 Swagger 表单及默认示例](swagger-screenshots/21-change-password-request.jpg)

截图记录了已展开的改密表单和 Swagger 默认示例。提交前用上方 JSON 替换默认示例。提交成功后，保留原 JWT 查本人详情，再分别用旧密码和新密码调用登录接口。改密响应和后续复核结果待补。
