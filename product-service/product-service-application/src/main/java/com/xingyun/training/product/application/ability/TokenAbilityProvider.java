package com.xingyun.training.product.application.ability;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.ability.AbilityConstants;
import com.xingyun.training.product.domain.ability.token.TokenAbility;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * <p> @description Token 能力提供者：按 provider 选择实现，默认 JWT；后续新增实现只需注册 Bean。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Component
public class TokenAbilityProvider {

    /** 所有 TokenAbility 实现 */
    private final List<TokenAbility> abilities;

    /** 装配可用的令牌实现。 */
    public TokenAbilityProvider(List<TokenAbility> abilities) {
        this.abilities = abilities;
    }

    /**
     * 默认实现：JWT。
     */
    public TokenAbility getDefault() {
        return get(AbilityConstants.JWT);
    }

    /**
     * 按 provider 获取实现。
     */
    public TokenAbility get(String provider) {
        return abilities.stream()
                .filter(ability -> Objects.equals(ability.provider(), provider))
                .findFirst()
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.INTERNAL_ERROR));
    }
}
