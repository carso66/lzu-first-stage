package com.xingyun.training.pay.domain.ability.user;

import com.xingyun.training.pay.domain.ability.AbilityProviderAware;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;

/**
 * 用户域能力端口：实时解析当前登录买家，失败时由实现转换为本域 BizException。
 * 认证信息由传输层透传，不接收客户端自报的买家编号，不缓存买家信息。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface UserAbility extends AbilityProviderAware {

    /**
     * 调用用户域当前买家能力（D01-A），返回可信的买家信息。
     * 上游 401 → UNAUTHORIZED；403/404、买家不存在/禁用或角色非 BUYER → FORBIDDEN；
     * 其他依赖/协议异常 → DEPENDENCY_UNAVAILABLE。买家 status 是否允许下单由领域服务判断。
     */
    BuyerInfo currentBuyer();
}
