package com.xingyun.training.product.domain.ability;

/**
 * <p> @description 能力实现标识：一个 ability 可以有多种实现，通过 provider 选择。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface AbilityProviderAware {

    /**
     * 实现标识，例如 jwt、bcrypt。
     */
    String provider();
}
