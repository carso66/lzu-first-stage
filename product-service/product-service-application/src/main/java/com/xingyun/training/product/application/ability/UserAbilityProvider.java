package com.xingyun.training.product.application.ability;

import com.xingyun.training.product.domain.ability.AbilityConstants;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import org.springframework.stereotype.Component;

import java.util.List;

/** 用户能力选择器；默认必须且只能装配一个真实 Feign 实现，缺失或重复时启动失败。 */
@Component
public class UserAbilityProvider {

    /** 构造时固定实现，避免运行时静默选择错误实现或降级到伪造身份。 */
    private final UserAbility defaultAbility;

    /** 复用用户域的 provider 标识机制，本轮不扩展多渠道配置或默认 Mock。 */
    public UserAbilityProvider(List<UserAbility> abilities) {
        List<UserAbility> candidates = abilities.stream()
                .filter(ability -> AbilityConstants.FEIGN.equals(ability.provider()))
                .toList();
        if (candidates.size() != 1) {
            throw new IllegalStateException("必须且只能配置一个用户服务 Feign 能力实现");
        }
        defaultAbility = candidates.getFirst();
    }

    /** 供后续 Cmd 用例取真实用户能力，不在这里读取 HTTP 或重复经营资格规则。 */
    public UserAbility getDefault() {
        return defaultAbility;
    }
}
