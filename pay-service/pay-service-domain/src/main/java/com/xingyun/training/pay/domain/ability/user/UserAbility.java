package com.xingyun.training.pay.domain.ability.user;

import com.xingyun.training.pay.domain.ability.AbilityProviderAware;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;

/**
 * <p> @description 查询买家资料和实时账号状态的外部能力，由 infrastructure-port 适配用户服务。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
public interface UserAbility extends AbilityProviderAware {

    /**
     * 按 buyerId 查询买家资料，按 accountId 查询实时账号状态，合并为 BuyerInfo。
     * 保留买家详情返回的买家 ID 和关联账号 ID，供领域服务核对归属。
     * 买家或账号不存在时抛出 FORBIDDEN，调用失败或响应不完整时抛出 INTERNAL_ERROR。
     */
    BuyerInfo getBuyerInfo(Long buyerId, Long accountId);
}
