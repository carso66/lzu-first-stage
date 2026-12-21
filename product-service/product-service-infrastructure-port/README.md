# product-service-infrastructure-port

此模块实现领域层声明的外部能力，隔离 OpenFeign 等技术细节。

- `port/ability` 放领域 Ability 的基础设施实现。
- `port/rpc` 放面向下游服务的代理。
- `port/config` 放远程调用配置，例如 Feign 请求头透传。

当前用户校验链路为：application 中的 `UserAbilityProvider` 提供 domain 定义的 `UserAbility`，本模块的 `UserAbilityImpl` 实现该接口并调用 `UserProxy` Feign 客户端。`UserProxy` 只声明商品域需要的卖家查询端点，请求路径、响应 DTO 和统一响应对象复用用户服务契约。响应解包、账号归属和卖家启用状态判断由 `UserAbilityImpl` 完成，不额外校验账号本身的启用状态。卖家不存在（HTTP 404）或禁用时返回 `false`；用户服务返回 401/403 时映射为对应的 `UNAUTHORIZED` / `FORBIDDEN` 业务异常，其他调用异常继续上抛，空响应或非成功业务码按系统异常处理。

`UserFeignConfiguration` 通过 `UserProxy` 的 `configuration` 单独加载，将当前 HTTP 请求的 `Authorization` 原样传递给用户服务。

本地联调时可设置 `USER_SERVICE_URL=http://localhost:8081` 直连用户服务；未设置该值时，Feign 按 `user-service` 服务名通过 Nacos 发现实例。
