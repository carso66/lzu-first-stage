# product-service-infrastructure-port

此模块实现领域层声明的外部能力，隔离 OpenFeign 等技术细节。

- `port/ability` 放领域 Ability 的基础设施实现。
- `port/rpc` 放面向下游服务的代理。
- `port/config` 放远程调用配置，例如 Feign 请求头透传。

当前用户校验链路由 `UserAbilityImpl` 调用本模块的 `UserProxy` 适配器，代理注入并调用 `user-service-client` 中的 `SellerFacade` OpenFeign 契约。Feign 请求拦截器和能力实现也位于本模块。请求路径、响应 DTO 和统一响应对象复用用户服务契约。拦截器将当前 HTTP 请求的 `Authorization` 原样传递给用户服务。调用按账号 ID 查询关联卖家，并校验账号归属和启用状态。

本地联调时可设置 `USER_SERVICE_URL=http://localhost:8081` 直连用户服务；未设置该值时，Feign 按 `user-service` 服务名通过 Nacos 发现实例。
