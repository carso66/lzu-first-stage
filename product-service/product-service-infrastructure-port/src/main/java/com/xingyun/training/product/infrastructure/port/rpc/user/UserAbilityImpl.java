package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.common.enums.category.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import com.xingyun.training.product.domain.aggregate.product.valueobject.SellerInfo;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * <p> @description 卖家校验能力实现：跨服务取数由 UserProxy 承担，这里只做业务判定。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Component
public class UserAbilityImpl implements UserAbility {

    private final UserProxy userProxy;

    public UserAbilityImpl(UserProxy userProxy) {
        this.userProxy = userProxy;
    }

    /**
     * 卖家不存在或已禁用统一抛 SELLER_UNAVAILABLE（4301 / HTTP 403）；非卖家身份在门面层已拦截。
     */
    @Override
    public SellerInfo verifySellerEnabled(Long sellerId) {
        SellerInfo seller = userProxy.querySeller(sellerId);
        if (!Objects.equals(seller.getStatus(), CommonStatusEnum.ENABLED.getCode())) {
            throw new BizException(ProductServiceErrorCode.SELLER_UNAVAILABLE);
        }
        return seller;
    }
}
