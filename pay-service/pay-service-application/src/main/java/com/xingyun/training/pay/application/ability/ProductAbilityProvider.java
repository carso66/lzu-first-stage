package com.xingyun.training.pay.application.ability;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.ability.AbilityConstants;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * <p> @description Product 能力提供者，通过实现标识选择能力。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Component
public class ProductAbilityProvider {

    /** 已注册的能力实现 */
    private final List<ProductAbility> abilities;

    /** 收集 Spring 注册的能力实现。 */
    public ProductAbilityProvider(List<ProductAbility> abilities) {
        this.abilities = abilities;
    }

    /** 获取默认的 FEIGN 实现。 */
    public ProductAbility getDefault() {
        return get(AbilityConstants.FEIGN);
    }

    /** 按实现标识选择能力，未注册时抛出系统业务异常。 */
    public ProductAbility get(String provider) {
        return abilities.stream()
                .filter(ability -> Objects.equals(ability.provider(), provider))
                .findFirst()
                .orElseThrow(() -> new BizException(PayServiceErrorCode.INTERNAL_ERROR));
    }
}
