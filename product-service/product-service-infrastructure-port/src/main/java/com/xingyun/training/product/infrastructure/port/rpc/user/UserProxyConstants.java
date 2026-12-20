package com.xingyun.training.product.infrastructure.port.rpc.user;

/** 用户域窄代理的通信常量，仅适配模块了解上游路径和通信细节。 */
public final class UserProxyConstants {

    /** 与用户域注册名保持一致，用于 Nacos/LoadBalancer 查找实例。 */
    public static final String SERVICE_NAME = "user-service";
    /** 独立 Feign 子上下文，避免与本地 ProductFacade 混淆。 */
    public static final String CONTEXT_ID = "currentSellerUserProxy";
    /** 已在用户域独立实现并提交的最小查询路径。 */
    public static final String CURRENT_SELLER_PATH = "/internal/sellers/current";
    /** 认证头原样透传，不签发替代 Token。 */
    public static final String AUTHORIZATION = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";
    /** 精简身份响应的防御性读取上限，不限制用户域正常身份字段。 */
    public static final int MAX_RESPONSE_BYTES = 16 * 1024;

    private UserProxyConstants() {
    }
}
