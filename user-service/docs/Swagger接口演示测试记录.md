# 用户服务 Swagger 接口演示测试记录

测试日期为 2026 年 12 月 12 日（新加坡时间），代码版本为 `44fae8d`。实测通过 Computer Use 操作 Swagger UI 的 **Try it out → Execute**，下表记录页面显示的实际请求和响应。JWT 已省略，只使用本地演示账号和测试手机号。

## 环境和复演准备

- 运行 `mvn -o -f user-service/pom.xml -DskipTests package` 打包。此次构建成功，下面的结果来自 Swagger 实测。
- 使用 `local` profile 和独立 H2 内存库。服务进程重启后，`schema.sql` 会重新建表，账号、买家、卖家记录需重新注册或创建。如果用 `LOCAL_H2_URL` 覆盖为文件库或独立 H2 服务，则按该数据库的配置处理。Swagger UI 可能保留旧 JWT，复演时先点击 **Authorize → Logout**，然后用新注册账号重新登录。
- 本次人为指定不可用的本地短信地址，验证降级响应。返回 `123456`，没有发送真实短信。注册请求本身没有验证码字段。

```powershell
java -jar user-service/user-service-server/target/user-service-server-1.0.0-SNAPSHOT.jar --spring.profiles.active=local --server.address=127.0.0.1 --server.port=18081 '--spring.datasource.url=jdbc:h2:mem:swagger_demo;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE' --app.sms.url=http://127.0.0.1:1/mock/sms
```

打开 [Swagger UI](http://127.0.0.1:18081/swagger-ui.html)。登录后复制 `data.token`，点 **Authorize**，粘贴裸 JWT。切换账号前在授权弹窗点击 **Logout**，然后填另一账号的 JWT。请求中的 ID 使用本轮实际注册响应，避免把 `userId`、`accountId` 和资料 ID 混用。此次买家的 `accountId=1`、`buyerId=1`，卖家的 `accountId=2`、`sellerId=1`，登录返回的卖家 `userId=2`。

## 按实际提交顺序记录

已实测 **16/17 个不同的业务接口**，共 22 次请求。19 次返回 `HTTP 200 / code 0`，3 次为预期的拒绝场景。改密的浏览器提交和改密后登录复核待完成。

| 顺序 | 操作和实际请求 | 身份与输入 | HTTP / 业务码 | Swagger 实际响应摘要 |
| ---: | --- | --- | --- | --- |
| 1 | 短信验证码 · `POST /api/accounts/sms-code` | 免登录，`{"phone":"13800000171"}` | `200 / 0` | `data.code="123456"` |
| 2 | 注册买家 · `POST /api/buyers/register` | 免登录，见下方注册请求 | `200 / 0` | `accountId=1`，`buyerId=1`，`status=1`，`cooperationStatus=1` |
| 3 | 注册卖家 · `POST /api/sellers/register` | 免登录，见下方注册请求 | `200 / 0` | `accountId=2`，`sellerId=1`，`status=1`，店铺名为“演示店铺” |
| 4 | 查询账号详情 · `GET /api/accounts/1` | 未授权 | `401 / 401` | “未登录或登录已过期”，`data=null` |
| 5 | 密码登录 · `POST /api/accounts/login` | `{"account":"demo_buyer","password":"TrainDemo123"}` | `200 / 0` | JWT，`accountId=1`，`role=BUYER`。随后在 Swagger 填入该 JWT |
| 6 | 查询账号详情 · `GET /api/accounts/1` | 买家 JWT | `200 / 0` | `account=demo_buyer`，`status=1`，`role=BUYER` |
| 7 | 创建账号 · `POST /api/accounts/create` | 买家 JWT，见下方创建请求 | `200 / 0` | `accountId=3`，`account=demo_extra`，`role=BUYER` |
| 8 | 分页查询账号 · `GET /api/accounts/page?page=1&size=10` | 买家 JWT，默认分页 | `200 / 0` | `total=3`，依次为 `demo_extra`、`demo_seller`、`demo_buyer` |
| 9 | 查询买家详情 · `GET /api/buyers/1` | 买家 JWT | `200 / 0` | `buyerId=1`，姓名为“演示买家”，`status=1`，`cooperationStatus=1` |
| 10 | 修改买家资料 · `PUT /api/buyers/1` | 买家 JWT，`{"name":"演示买家已更新","cooperationStatus":2}` | `200 / 0` | 返回新姓名，`cooperationStatus=2` |
| 11 | 停用买家 · `PUT /api/buyers/1/status` | 买家 JWT，`{"status":0}` | `200 / 0` | `message=success`，`data=null` |
| 12 | 分页查询买家 · `GET /api/buyers/page?page=1&size=10` | 买家 JWT，默认分页 | `200 / 0` | `total=1`，回读到新姓名、`cooperationStatus=2` 和 `status=0` |
| 13 | 密码登录 · `POST /api/accounts/login` | `{"account":"demo_seller","password":"TrainDemo123"}` | `200 / 0` | JWT，`accountId=2`，`role=SELLER`。随后在 Swagger 切换到卖家 JWT |
| 14 | 查询卖家详情 · `GET /api/sellers/1` | 卖家 JWT | `200 / 0` | `sellerId=1`，姓名为“演示卖家”，`shopName=演示店铺`，`status=1` |
| 15 | 修改卖家资料 · `PUT /api/sellers/1` | 卖家 JWT，`{"name":"演示卖家已更新","shopName":"演示店铺已更新"}` | `200 / 0` | 返回新姓名和新店铺名 |
| 16 | 停用卖家 · `PUT /api/sellers/1/status` | 卖家 JWT，`{"status":0}` | `200 / 0` | `message=success`，`data=null` |
| 17 | 分页查询卖家 · `GET /api/sellers/page?page=1&size=10` | 卖家 JWT，默认分页 | `200 / 0` | `total=1`，回读到新姓名、新店铺名和 `status=0` |
| 18 | 停用账号 · `PUT /api/accounts/2/status` | 卖家 JWT，操作本人账号，`{"status":0}` | `200 / 0` | `message=success`，`data=null` |
| 19 | 查询账号详情 · `GET /api/accounts/2` | 卖家已签发的 JWT | `200 / 0` | 回读到卖家登录账号 `status=0`，已签发 JWT 仍可查询 |
| 20 | 密码登录 · `POST /api/accounts/login` | 以卖家原测试密码重新登录 | `403 / 1003` | “账号已禁用”，`data=null` |
| 21 | 密码登录 · `POST /api/accounts/login` | 以买家原测试密码重新登录 | `200 / 0` | 买家仍可登录，获得买家 JWT |
| 22 | 查询账号详情 · `GET /api/accounts/1` | 清空 Swagger 授权，复核未授权请求 | `401 / 401` | “未登录或登录已过期”。复核后切回买家 JWT |
| 23 | 修改密码 · `PUT /api/accounts/1/password` | 买家 JWT，操作本人。原测试密码见上表，新密码由操作者填写 | 待操作 | 等待人工填写并提交，之后用旧密码和新密码分别登录复核 |

## 注册与创建请求

买家注册（第 2 步）

```json
{"account":"demo_buyer","password":"TrainDemo123","name":"演示买家","phone":"13800000171"}
```

卖家注册（第 3 步）

```json
{"account":"demo_seller","password":"TrainDemo123","name":"演示卖家","phone":"13800000172","shopName":"演示店铺"}
```

创建额外账号（第 7 步）

```json
{"account":"demo_extra","password":"TrainDemo123","name":"演示附加账号","phone":"13800000173","role":"BUYER"}
```

## 向导师展示的顺序

1. 从内存 H2 的空表开始，注册买家和卖家并记下返回 ID。短信验证码可在注册前单独展示。
2. 用同一个账号详情接口做前后对照，先演示 `401`，再登录、点 **Authorize**，重试得到 `200`。
3. 创建额外账号并查分页，展示总数为 3。买家和卖家分别做详情、资料修改、停用和分页回读。
4. 区分买家或卖家资料的状态与登录账号的状态。以卖家身份停用它自己的账号，同一 JWT 仍可查询详情，但再次登录会返回 `403`。
5. 用仍可登录的买家账号改密，再用旧密码和新密码分别登录，验证密码变化。
