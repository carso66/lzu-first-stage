package com.xingyun.training.product.domain.ability.user;

/**
 * <p> @description 按登录账号校验卖家资格的领域能力。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface UserAbility {

    /**
     * 判断账号及其关联的卖家是否均存在且启用。
     * 查询失败由调用方按调用异常处理。
     */
    boolean isSellerEnabled(Long accountId);
}
