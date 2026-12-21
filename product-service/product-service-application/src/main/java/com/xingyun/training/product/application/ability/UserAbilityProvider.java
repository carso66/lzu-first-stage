package com.xingyun.training.product.application.ability;

import com.xingyun.training.product.domain.ability.user.UserAbility;
import org.springframework.stereotype.Component;

/**
 * <p> @description 为应用编排提供用户领域能力，当前使用唯一的用户服务实现。
 *
 * @author : 李松岩
 * @date : 2026-12-16
 **/
@Component
public class UserAbilityProvider {

    /** 用户领域能力，由基础设施适配器实现。 */
    private final UserAbility userAbility;

    /** 装配用户领域能力。 */
    public UserAbilityProvider(UserAbility userAbility) {
        this.userAbility = userAbility;
    }

    /** 获取当前用户领域能力。 */
    public UserAbility getDefault() {
        return userAbility;
    }
}
