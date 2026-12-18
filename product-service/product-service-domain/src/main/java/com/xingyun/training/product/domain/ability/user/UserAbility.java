package com.xingyun.training.product.domain.ability.user;

import com.xingyun.training.product.common.exception.BizException;

/** 商品域依赖的用户服务能力。 */
public interface UserAbility {
    /**
     * 校验卖家档案归属，并确认档案和账号均启用且账号角色为 SELLER。
     *
     * @param sellerId 发布请求中的卖家档案 ID
     * @param accountId 从验签后的登录上下文取得的账号 ID
     * @throws BizException 核验失败或用户服务不可用时抛出
     */
    void verifySellerEnabled(Long sellerId, Long accountId);
}
