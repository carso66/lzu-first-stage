# pay-service · 支付域（下单 + 支付）

W3 项目。DDD 多模块骨架已初始化，已实现下单、查询与模拟支付主链路（订单取消选修未开放，第 11 步已验收并提交，详见进度文档）。

## 启动

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export PATH=$JAVA_HOME/bin:$PATH
mvn -f pay-service/pom.xml -DskipTests clean package
java -jar pay-service/pay-service-server/target/pay-service-server-1.0.0-SNAPSHOT.jar
```

Swagger：http://localhost:8083/swagger-ui.html

默认 `local` 使用内存 H2。独立 H2、Nacos 联调和 `dev` 启动见 [环境配置与启动](../tools/README.md)。

## 范围

- 下单：买家、商品/SKU、数量；服务端算金额；商品快照；扣库存；生成订单。
- 订单详情、订单列表。
- 发起支付：创建支付单；mock 渠道。
- 支付成功：mock 回调/查询；订单转已支付。
- 重复支付幂等；取消订单（选修，本轮未实现）。

## 依赖

- 用户服务：买家登录、token、买家信息。
- 商品服务：SKU 查询、扣库存。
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

## 必修

- 下单金额=Σ明细；商品快照；库存扣减；订单/支付状态机。
- 重复支付幂等；非法状态拒绝。
- 跨服务调用：通过 ProductProxy/UserProxy 走 Facade，不跨库 join。

## 选修

- 超时关单；支付回调验签（mock）；订单列表索引优化；Feign 超时/重试。
- 取消订单（回补库存；选修，本轮未实现，入口不暴露 `/api/orders/{orderNo}/cancel`）。

## 文档

- [PRD](docs/PRD.md)
- [W3 支付域技术方案](<docs/W3 支付域技术方案.md>)（v0.9.4，设计基线）
- [W3 支付域开发进度](<docs/支付域开发进度.md>)（实时进度、验收与提交记录）

## W3 任务

1. 读 PRD，画订单/支付聚合、状态机、表。
2. 初始化 pay-service，接 Nacos、用户 token、商品 Feign。
3. 实现下单、扣库存、订单查询。
4. 实现支付、重复支付幂等、mock 回调。
5. 单测 + Swagger + PR。
