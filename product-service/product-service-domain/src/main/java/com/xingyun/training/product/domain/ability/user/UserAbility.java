package com.xingyun.training.product.domain.ability.user;

/**
 * 卖家能力（跨服务防腐端口）：校验当前登录卖家存在且启用。
 *
 * <p>卖家身份 = 当前登录者，由 token → TokenInterceptor → UserContext 承载；
 * 实现方（infrastructure-port 的 {@code UserAbilityImpl}）内部通过
 * {@code UserContext.get().getUserId()} 取卖家 ID，调用 user-service
 * {@code GET /api/sellers/{sellerId}}（SellerFacade.detail）判断 status
 * （1 启用 / 0 禁用）。卖家不存在或已禁用时抛出 {@code BizException}（FORBIDDEN=403）。
 */
public interface UserAbility {

    /**
     * 校验当前卖家存在且启用。
     */
    void verifySellerEnabled();
}
