package com.xingyun.training.product.domain.ability;

/** 外部能力实现标识；沿用用户域 Provider 机制，不依赖 Spring 或具体通信框架。 */
public interface AbilityProviderAware {

    /** 返回能力实现的稳定名称，供应用层选择具体实现。 */
    String provider();
}
