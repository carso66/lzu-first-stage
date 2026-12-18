# product-service-infrastructure-port

商品域外部调用适配层。

- `UserProxy` 使用 OpenFeign 调用 `user-service` 的卖家详情接口。
- `UserAbilityImpl` 将跨服务响应转成领域侧卖家启用校验。
- `FeignTokenRelayConfiguration` 将当前 HTTP 请求中的 `Authorization` 透传到下游。
