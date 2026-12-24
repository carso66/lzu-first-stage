package com.xingyun.training.pay.infrastructure.port.rpc.user;

/** 用户域窄代理的通信常量，仅适配模块了解上游路径与通信细节。 */
public final class UserProxyConstants {

    /** 与用户域注册名保持一致，用于 Nacos/LoadBalancer 查找真实实例。 */
    public static final String SERVICE_NAME = "user-service";
    /** 独立 Feign 子上下文，避免与商品域代理或本地 Facade 混淆。 */
    public static final String CONTEXT_ID = "payUserProxy";
    /** 用户域已实现的当前买家内部入口：无参，身份由原 Token 决定。 */
    public static final String CURRENT_BUYER_PATH = "/internal/buyers/current";
    /** 认证头原样透传，不签发替代 Token。 */
    public static final String AUTHORIZATION = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";
    /** 买家身份响应的防御性读取上限，避免意外大正文无限占用内存。 */
    public static final int MAX_RESPONSE_BYTES = 16 * 1024;

    private UserProxyConstants() {
    }
}
