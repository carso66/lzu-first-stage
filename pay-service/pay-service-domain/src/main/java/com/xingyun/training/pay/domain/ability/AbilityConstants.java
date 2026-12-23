package com.xingyun.training.pay.domain.ability;

/**
 * 能力实现名称常量；本轮仅使用真实用户服务/商品服务 Feign 实现。
 */
public final class AbilityConstants {

    /** 真实 HTTP/Feign 适配；不提供默认成功的 Mock 能力。 */
    public static final String FEIGN = "feign";

    private AbilityConstants() {
    }
}
