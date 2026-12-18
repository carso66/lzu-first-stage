package com.xingyun.training.product.application.ability;

import com.xingyun.training.product.domain.ability.user.UserAbility;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 给商品用例提供用户核验能力。 */
@Component
@RequiredArgsConstructor
public class UserAbilityProvider {
    private final UserAbility userAbility;

    /** 检查卖家档案是否属于当前登录账号，以及卖家是否可用。 */
    public void verifySellerEnabled(Long sellerId, Long accountId) {
        userAbility.verifySellerEnabled(sellerId, accountId);
    }
}
