package com.xingyun.training.pay.domain.ability.user;

import com.xingyun.training.pay.domain.ability.AbilityProviderAware;

import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;

/**
 * <p> @description 按登录账号查询买家资料的外部能力，由 infrastructure-port 适配用户服务。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface UserAbility extends AbilityProviderAware {

    /**
     * 按账号 ID 查询买家，返回真实买家 ID、关联账号及账号和买家启用状态。
     * 未关联买家时抛出 FORBIDDEN，调用失败或响应不完整时抛出 INTERNAL_ERROR。
     */
    BuyerInfo getBuyerByAccountId(Long accountId);
}
