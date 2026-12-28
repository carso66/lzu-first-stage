# pay-service · 支付域（下单 + 支付）

W3 项目，提供下单、订单查询与取消、发起支付、支付查询和模拟成功回调。

## 启动

在仓库根目录先安装上游 client 及其依赖，再打包支付服务。

```bash
mvn -f user-service/pom.xml -pl user-service-client -am -DskipTests install
mvn -f product-service/pom.xml -pl product-service-client -am -DskipTests install
mvn -f pay-service/pom.xml -DskipTests clean package
java -jar pay-service/pay-service-server/target/pay-service-server-1.0.0-SNAPSHOT.jar
```

本地直连联调时，将 `USER_SERVICE_URL` 和 `PRODUCT_SERVICE_URL` 分别设为用户、商品服务的 HTTP 地址。使用 Nacos 联调时，留空这两个变量，Feign 按服务名发现实例。

Swagger：http://localhost:8083/swagger-ui.html

六条买家接口通过 Swagger 的 **Authorize** 输入用户服务签发的 JWT。`test-lz` 和 `local` 环境默认开启模拟成功回调，启用后该回调可直接调用；需要关闭时设置 `PAYMENT_MOCK_CALLBACK_ENABLED=false`。

默认使用测试环境 `test-lz`，连接测试 Nacos 与 MySQL；先按 [测试环境部署说明](deploy/test-lz/README.md) 初始化数据库并发布 `pay-service.yml`。测试环境关闭自动建表和 H2 控制台，JWT 密钥必须与测试 User 服务一致。

本地开发显式指定 `--spring.profiles.active=local`，使用内存 H2，控制台路径为 `/h2-console`。本地用户服务若通过 `LOCAL_JWT_SECRET` 更换签名密钥，支付服务使用相同的配置值。原有 MySQL 和 Nacos 联调可显式启用 `mysql,nacos` profile。

## 范围

- 下单：买家、商品/SKU、数量；服务端算金额；商品快照；扣库存；生成订单。
- 订单详情、订单列表。
- 发起支付：创建支付单；mock 渠道。
- 支付成功：mock 回调/查询；订单转已支付。
- 重复支付幂等；取消订单（可选，回补库存）。

## 依赖

- 用户服务：买家登录、token、买家信息。
- 商品服务：SKU 查询、扣库存与回补库存。
- 数据库：mall_trade。
- Nacos：注册/配置；无网关。

## 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/orders | 下单 |
| GET | /api/orders/{orderNo} | 订单详情 |
| GET | /api/orders/page | 订单分页 |
| POST | /api/payments | 发起支付 |
| GET | /api/payments/{paymentNo} | 支付查询 |
| POST | /api/payments/{paymentNo}/mock-success | mock 支付成功 |
| POST | /api/orders/{orderNo}/cancel | 取消订单（可选） |

## 必修

- 下单金额=Σ明细；商品快照；库存扣减；订单/支付状态机。
- 重复支付幂等；非法状态拒绝。
- 跨服务调用：通过 ProductProxy/UserProxy 走 Facade，不跨库 join。

## 选修

- 超时关单；支付回调验签（mock）；订单列表索引优化；Feign 超时/重试。

## 文档

- [PRD](docs/PRD.md)

## W3 任务

1. 读 PRD，画订单/支付聚合、状态机、表。
2. 初始化 pay-service，接 Nacos、用户 token、商品 Feign。
3. 实现下单、扣库存、订单查询。
4. 实现支付、重复支付幂等、mock 回调。
5. 单测 + Swagger + PR。
