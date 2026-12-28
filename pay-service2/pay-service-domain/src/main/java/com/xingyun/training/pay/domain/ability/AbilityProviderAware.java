package com.xingyun.training.pay.domain.ability;

/**
 * <p> @description 可路由能力的实现标识契约。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface AbilityProviderAware {

    /** 返回能力实现标识。 */
    String provider();
}
