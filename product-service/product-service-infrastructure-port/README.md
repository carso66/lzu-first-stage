# product-service-infrastructure-port

此模块实现领域层声明的外部能力，隔离 OpenFeign 等技术细节。

- `port/ability` 放领域 Ability 的基础设施实现。
- `port/rpc` 放面向下游服务的代理。
- `port/config` 放远程调用配置，例如 Feign 请求头透传。

application 中的 `UserAbilityProvider` 提供 domain 定义的 `UserAbility`。`UserAbilityImpl` 通过 `UserProxy` 查询卖家，校验返回的关联账号与登录账号一致且卖家处于启用状态。`UserProxy` 调用 `user-service-client` 提供的 `SellerFacade.detailByAccountId`，负责解包响应和映射错误，并通过 `UserRpcConverter` 转换为本地 `SellerInfo`。

卖家不存在（HTTP 404）或禁用时，能力校验返回 `false`。代理将用户服务返回的 401/403 映射为 `UNAUTHORIZED` / `FORBIDDEN`，将空响应或其他非成功业务码映射为系统异常，并继续传播其他 Feign 异常。

商品服务通过 `sellerFacade` 的客户端配置注册 `UserAuthorizationInterceptor`，将当前 HTTP 请求的 `Authorization` 原样传递给用户服务。

本地联调时可设置 `USER_SERVICE_URL=http://localhost:8081` 直连用户服务；未设置该值时，Feign 按 `user-service` 服务名通过 Nacos 发现实例。
