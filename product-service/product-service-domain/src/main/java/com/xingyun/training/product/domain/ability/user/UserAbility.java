package com.xingyun.training.product.domain.ability.user;

/**
 * <p> @description 按登录账号校验卖家资格的领域能力。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface UserAbility {

    /**
     * 判断指定账号关联的卖家是否存在且启用，不校验账号本身的启用状态。
     * 卖家不存在或禁用时返回 false，鉴权失败或查询失败抛出异常。
     */
    boolean isSellerEnabled(Long accountId);
}
