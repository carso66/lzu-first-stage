package com.xingyun.training.pay.domain.ability;

/**
 * 外部能力实现标识，供应用层选择具体实现；领域接口不依赖 Spring 或通信框架。
 */
public interface AbilityProviderAware {

    /** 返回能力实现的稳定名称，真实 Feign 实现返回 {@link AbilityConstants#FEIGN}。 */
    String provider();
}
