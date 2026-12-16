package com.xingyun.training.product.domain.ability.token;

import com.xingyun.training.product.domain.ability.AbilityProviderAware;
import com.xingyun.training.product.domain.aggregate.account.valueobject.UserContext;

/**
 * <p> @description Token 能力：签发/解析登录态。当前实现是 JWT，后续可扩展 Redis、OAuth2 等实现。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface TokenAbility extends AbilityProviderAware {

    /**
     * 签发 token。
     */
    String issue(UserContext userContext);

    /**
     * 解析 token。
     */
    UserContext parse(String token);
}
