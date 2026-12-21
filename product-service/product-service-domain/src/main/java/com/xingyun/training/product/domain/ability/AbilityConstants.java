package com.xingyun.training.product.domain.ability;

/** 能力实现名称常量；本轮仅增加真实用户服务 Feign 实现。 */
public final class AbilityConstants {

    /** 真实 HTTP/Feign 适配，不提供默认成功的 Mock 身份实现。 */
    public static final String FEIGN = "feign";

    private AbilityConstants() {
    }
}
