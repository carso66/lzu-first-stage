package com.xingyun.training.product.domain.ability.user;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

/**
 * 本域拥有的不可变卖家身份结果；两个编号来自不同聚合，不要求相等。
 * 这里只保证编号完整，真实角色、状态和归属可信性由 UserAbility 的远程校验保证。
 */
@Getter
@EqualsAndHashCode
@ToString
public final class SellerIdentity {

    /** 当前已验证账号的真实编号。 */
    private final Long accountId;
    /** 由账号关联查询得到的真实卖家编号。 */
    private final Long sellerId;

    private SellerIdentity(Long accountId, Long sellerId) {
        this.accountId = accountId;
        this.sellerId = sellerId;
    }

    /** 显式构造合法编号；适配层须先检查远程协议，避免将上游脏数据误报为客户端参数错误。 */
    public static SellerIdentity of(Long accountId, Long sellerId) {
        if (accountId == null || accountId <= 0 || sellerId == null || sellerId <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        return new SellerIdentity(accountId, sellerId);
    }
}
