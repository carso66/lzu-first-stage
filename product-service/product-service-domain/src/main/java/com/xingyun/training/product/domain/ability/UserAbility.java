package com.xingyun.training.product.domain.ability;

/**
 * <p> @description 用户服务能力端口：校验账号关联的卖家是否存在且启用。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface UserAbility {

    /** 账号对应的卖家存在且处于启用状态时返回 true。 */
    boolean isSellerEnabled(Long accountId);
}
