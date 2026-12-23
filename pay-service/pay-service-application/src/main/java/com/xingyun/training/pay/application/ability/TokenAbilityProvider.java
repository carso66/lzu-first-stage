package com.xingyun.training.pay.application.ability;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.ability.AbilityConstants;
import com.xingyun.training.pay.domain.ability.token.TokenAbility;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * <p> @description Token 能力提供者，通过实现标识选择能力。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Component
public class TokenAbilityProvider {

    /** 已注册的能力实现 */
    private final List<TokenAbility> abilities;

    /** 收集 Spring 注册的能力实现。 */
    public TokenAbilityProvider(List<TokenAbility> abilities) {
        this.abilities = abilities;
    }

    /** 获取默认的 JWT 实现。 */
    public TokenAbility getDefault() {
        return get(AbilityConstants.JWT);
    }

    /** 按实现标识选择能力，未注册时抛出系统业务异常。 */
    public TokenAbility get(String provider) {
        return abilities.stream()
                .filter(ability -> Objects.equals(ability.provider(), provider))
                .findFirst()
                .orElseThrow(() -> new BizException(PayServiceErrorCode.INTERNAL_ERROR));
    }
}
