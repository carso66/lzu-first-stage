package com.xingyun.training.product.infrastructure.port.user;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.ability.UserAbility;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import feign.FeignException;
import org.springframework.stereotype.Component;

@Component
public class UserAbilityImpl implements UserAbility {
    private final UserProxy userProxy;

    public UserAbilityImpl(UserProxy userProxy) {
        this.userProxy = userProxy;
    }

    @Override
    public void verifySellerEnabled(Long sellerId) {
        if (sellerId == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        ApiResponse<SellerResponse> response;
        try {
            response = userProxy.detail(sellerId);
        } catch (FeignException.NotFound e) {
            throw new BizException(ErrorCode.FORBIDDEN, "卖家不存在或已禁用");
        } catch (FeignException.Unauthorized e) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        } catch (FeignException.Forbidden e) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        SellerResponse seller = response == null ? null : response.getData();
        if (response == null || response.getCode() != 0 || seller == null
                || !sellerId.equals(seller.getSellerId()) || !Integer.valueOf(1).equals(seller.getStatus())) {
            throw new BizException(ErrorCode.FORBIDDEN, "卖家不存在或已禁用");
        }
    }
}
