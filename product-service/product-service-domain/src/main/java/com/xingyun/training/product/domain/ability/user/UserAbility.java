package com.xingyun.training.product.domain.ability.user;

import com.xingyun.training.product.domain.aggregate.product.valueobject.SellerInfo;

/**
 * <p> @description 用户服务跨服务能力接口：仅声明“我需要什么能力”，不关心怎么调（§四.2）；
 * <p> 实现放 infrastructure-port（OpenFeign），domain 内不得出现 Feign 注解、HTTP 客户端或 URL 细节。
 * <p> 无多实现，按 D7 不引入 AbilityProviderAware / *Provider。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface UserAbility {

    /**
     * 校验卖家是否存在且处于启用状态；不存在或已禁用统一抛 SELLER_UNAVAILABLE（4301 / HTTP 403）。
     *
     * @param sellerId 卖家身份 id，取自当前登录上下文的 identityId
     * @return 卖家快照值对象
     */
    SellerInfo verifySellerEnabled(Long sellerId);
}
