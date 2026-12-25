# pay-service-infrastructure-port

## 第 8 步 · 上游适配

- 用户域 `GET /api/buyers/{buyerId}` 使用真实买家 ID。适配器保留买家 ID、关联账号 ID、姓名和启用状态。
- 商品域 `GET /internal/skus/{skuId}` 提供价格、库存和可售状态。通过 `GET /api/products/{id}` 补充商品名称。
- 商品域 `POST /internal/skus/{skuId}/deduct` 接收 `quantity`。业务码为零且 `data=true` 才确认已扣减。
- 两个 Feign 客户端透传当前请求的 `Authorization`。扣减关闭自动重试和重定向。

## 本地验证和真实联调

本地 HTTP 替身用于验证路径、Token、数据转换和失败处理。可以通过 `spring.cloud.openfeign.client.config.payUserProxy.url` 和 `spring.cloud.openfeign.client.config.payProductProxy.url` 指定上游地址。未配置地址时，使用 `user-service` 和 `product-service` 做服务发现。

真实三服务联调待完成。登录 Token 中的账号 ID 如何映射为真实买家 ID、联调所用 W2 版本，以及库存回补契约三项仍待确认。当前核对的 W2 代码用 `4202` 同时表示缺货和不可售。收到明确拒绝后只读核对当前 SKU，可确认不可售时返回参数错误，可确认缺货时返回 `5102`，无法区分时保留系统错误。扣减响应本身无法确认时保留结果未知的异常，供后续下单编排记录。
