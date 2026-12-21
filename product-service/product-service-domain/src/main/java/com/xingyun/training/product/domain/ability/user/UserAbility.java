package com.xingyun.training.product.domain.ability.user;

import com.xingyun.training.product.domain.ability.AbilityProviderAware;

/**
 * 用户域外部能力端口：商品业务只依赖本域身份结果，不依赖用户域 DTO 或 Feign。
 * 传输层负责透传本次请求的原始认证信息，失败时必须拒绝，不能猜测卖家编号。
 */
public interface UserAbility extends AbilityProviderAware {

    /**
     * 实时查询当前有效卖家，角色须为 SELLER，账号与档案均存在、启用且正确关联。
     *
     * @param accountId 已验证登录上下文中的账号编号，不允许直接使用客户端自报编号
     * @return 属于该账号的真实卖家身份，不缓存经营资格
     */
    SellerIdentity currentSeller(Long accountId);
}
