package com.xingyun.training.pay.domain.ability.user;

import com.xingyun.training.pay.domain.valueobject.BuyerInfo;

/**
 * 用户域外部能力；第8步组合买家详情和关联账号详情，原样透传当前买家Token。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
public interface UserAbility {

    /**
     * 查询真实买家档案，再按档案中的 accountId 查询账号，返回双方实时状态。
     * 档案或账号缺失、下游明确拒绝访问时抛 FORBIDDEN；网络故障抛 INTERNAL_ERROR。
     * 已存在但禁用的状态如实返回，后续领域规则核对启用、角色和当前登录身份。
     * @param buyerId 买家档案编号，不是账号编号
     * @return 含买家和账号状态的 Pay 信息对象，不返回 null
     */
    BuyerInfo getBuyer(Long buyerId);
}
