package com.xingyun.training.pay.domain.ability.token;

import com.xingyun.training.pay.domain.ability.AbilityProviderAware;

import com.xingyun.training.pay.domain.aggregate.account.valueobject.UserContext;

/**
 * <p> @description 登录凭证签发与解析能力，使用领域登录上下文传递身份。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface TokenAbility extends AbilityProviderAware {

    /** 按账号、业务身份、角色和名称签发登录凭证。 */
    String issue(UserContext userContext);

    /** 验证凭证并解析登录上下文，无效或过期凭证抛出异常，由鉴权入口返回 401。 */
    UserContext parse(String token);
}
