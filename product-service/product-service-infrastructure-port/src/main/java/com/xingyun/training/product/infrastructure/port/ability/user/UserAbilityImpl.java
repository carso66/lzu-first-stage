package com.xingyun.training.product.infrastructure.port.ability.user;

import com.xingyun.training.product.domain.ability.UserAbility;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * <p> @description 用户能力实现：卖家存在、accountId 归属一致且 effectiveEnabled == true。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class UserAbilityImpl implements UserAbility {

    private final UserProxy userProxy;

    public UserAbilityImpl(UserProxy userProxy) {
        this.userProxy = userProxy;
    }

    @Override
    public boolean isSellerEnabled(Long accountId) {
        if (accountId == null) {
            return false;
        }
        SellerResponse seller = userProxy.findSellerByAccountId(accountId);
        return seller != null
                && Objects.equals(accountId, seller.getAccountId())
                && Boolean.TRUE.equals(seller.getEffectiveEnabled());
    }
}
