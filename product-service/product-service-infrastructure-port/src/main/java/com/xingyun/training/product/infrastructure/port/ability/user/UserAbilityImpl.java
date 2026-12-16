package com.xingyun.training.product.infrastructure.port.ability.user;

import com.xingyun.training.product.domain.ability.UserAbility;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * <p> @description 用户能力实现：按账号校验卖家存在、归属一致且处于启用状态。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class UserAbilityImpl implements UserAbility {

    /** 卖家启用状态码。 */
    private static final int SELLER_ENABLED = 1;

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
                && seller.getStatus() != null
                && seller.getStatus() == SELLER_ENABLED;
    }
}
