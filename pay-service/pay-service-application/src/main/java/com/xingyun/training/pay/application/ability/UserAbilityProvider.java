package com.xingyun.training.pay.application.ability;

import com.xingyun.training.pay.domain.ability.AbilityConstants;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 用户能力选择器：必须且只能选择到一个真实 Feign 实现，缺失或重复时启动立即失败。
 */
@Component
public class UserAbilityProvider {

    /** 构造时固定实现，避免运行时静默选择错误实现或降级到伪造身份。 */
    private final UserAbility defaultAbility;

    /** 只接受 provider=feign 的唯一实现；不提供默认成功的 Mock。 */
    public UserAbilityProvider(List<UserAbility> abilities) {
        List<UserAbility> candidates = abilities.stream()
                .filter(ability -> AbilityConstants.FEIGN.equals(ability.provider()))
                .toList();
        if (candidates.size() != 1) {
            throw new IllegalStateException("必须且只能配置一个用户服务 Feign 能力实现");
        }
        defaultAbility = candidates.getFirst();
    }

    /** 供后续用例编排取真实用户能力，不在这里读取 HTTP 或判断业务资格。 */
    public UserAbility getDefault() {
        return defaultAbility;
    }
}
