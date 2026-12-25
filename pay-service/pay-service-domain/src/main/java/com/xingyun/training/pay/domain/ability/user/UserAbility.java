package com.xingyun.training.pay.domain.ability.user;

import com.xingyun.training.pay.domain.valueobject.BuyerInfo;

/**
 * 用户域能力端口。
 * <p>W3 本轮第 6 步明确买家身份入参。
 *
 * @author 训练项目组
 * @date 2026-11-28
 */
public interface UserAbility {
    /**
     * 通过用户域按真实买家 ID 读取买家信息和启用状态。
     *
     * @param buyerId 用户域买家 ID，对应买家档案而非登录账号 ID
     * @return 用户域返回的买家信息
     */
    BuyerInfo getBuyer(Long buyerId);
}
