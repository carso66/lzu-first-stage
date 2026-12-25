package com.xingyun.training.pay.infrastructure.port.ability.user;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.ability.AbilityConstants;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;
import com.xingyun.training.pay.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.pay.infrastructure.port.rpc.user.UserRpcConverter;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * <p> @description 查询买家档案及实时账号状态，提供给订单领域使用。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Service
@RequiredArgsConstructor
public class UserAbilityImpl implements UserAbility {

    private final UserProxy userProxy;

    /** 返回 Feign 能力实现的标识。 */
    @Override
    public String provider() {
        return AbilityConstants.FEIGN;
    }

    /** 合并买家档案和实时账号状态，保留买家归属字段供领域校验。 */
    @Override
    public BuyerInfo getBuyerInfo(Long buyerId, Long accountId) {
        if (buyerId == null || accountId == null) {
            throw new BizException(PayServiceErrorCode.FORBIDDEN);
        }
        BuyerResponse buyer = userProxy.getBuyer(buyerId);
        if (buyer.getBuyerId() == null || buyer.getAccountId() == null || buyer.getStatus() == null) {
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
        AccountResponse account = userProxy.getAccount(accountId);
        if (account.getAccountId() == null || account.getStatus() == null) {
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
        if (!accountId.equals(account.getAccountId())) {
            throw new BizException(PayServiceErrorCode.FORBIDDEN);
        }
        return UserRpcConverter.INSTANCE.toBuyerInfo(buyer, account);
    }
}
