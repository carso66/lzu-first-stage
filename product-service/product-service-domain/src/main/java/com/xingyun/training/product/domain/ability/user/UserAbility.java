package com.xingyun.training.product.domain.ability.user;

/**
 * 用户服务提供的外部能力。
 */
public interface UserAbility {

    /**
     * 校验当前登录账号是否为有效卖家。
     *
     * @param accountId 当前登录账号ID
     */
    void checkSellerEnabled(Long accountId);
}