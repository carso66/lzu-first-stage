package com.xingyun.training.pay.infrastructure.port.rpc.product;

/** 商品域窄代理的通信常量，仅适配模块了解上游路径与通信细节。 */
public final class ProductProxyConstants {

    /** 与商品域注册名保持一致，用于 Nacos/LoadBalancer 查找真实实例。 */
    public static final String SERVICE_NAME = "product-service";
    /** 独立 Feign 子上下文，避免与用户域代理或本地 Facade 混淆。 */
    public static final String CONTEXT_ID = "payProductProxy";
    /** 商品域内部 SKU 查询入口。 */
    public static final String SKU_PATH = "/internal/skus/{skuId}";
    /** 商品域内部条件扣库存入口；不允许自动重试。 */
    public static final String SKU_DEDUCT_PATH = "/internal/skus/{skuId}/deduct";
    /** 商品域详情入口，支付域只读取 id 与 name。 */
    public static final String PRODUCT_PATH = "/api/products/{id}";
    /** 认证头原样透传，不签发替代 Token。 */
    public static final String AUTHORIZATION = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";
    /** SKU 与扣库存响应的读取上限。 */
    public static final int MAX_RESPONSE_BYTES = 16 * 1024;
    /** 商品详情可能包含完整 SKU 列表，单独设置更宽松但有界的读取上限。 */
    public static final int MAX_PRODUCT_RESPONSE_BYTES = 512 * 1024;

    private ProductProxyConstants() {
    }
}
