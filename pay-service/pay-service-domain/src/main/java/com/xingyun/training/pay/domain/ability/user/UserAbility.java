package com.xingyun.training.pay.domain.ability.user;

import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;

/**
 * <p> @description 用户域能力端口：查买家。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface UserAbility {
    BuyerInfo getBuyer(Long buyerId);
}
