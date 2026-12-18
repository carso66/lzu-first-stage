package com.xingyun.training.product.infrastructure.port.ability.user;

import com.xingyun.training.product.domain.ability.user.UserAbility;
import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import feign.FeignException;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * <p> @description 通过用户服务校验账号关联的卖家是否存在且启用。
 *
 * @author : 李松岩
 * @date : 2026-12-16
 **/
@Service
public class UserAbilityImpl implements UserAbility {

    /** 用户服务卖家查询代理。 */
    private final UserProxy userProxy;

    /** 注入用户服务查询代理。 */
    public UserAbilityImpl(UserProxy userProxy) {
        this.userProxy = userProxy;
    }

    /** 检查卖家是否属于指定账号且处于启用状态，账号 ID 为空时返回 false。 */
    @Override
    public boolean isSellerEnabled(Long accountId) {
        if (accountId == null) {
            return false;
        }
        ApiResponse<SellerResponse> response;
        try {
            response = userProxy.findSellerByAccountId(accountId);
        } catch (FeignException.NotFound exception) {
            return false;
        } catch (FeignException.Unauthorized exception) {
            throw new BizException(ProductServiceErrorCode.UNAUTHORIZED);
        } catch (FeignException.Forbidden exception) {
            throw new BizException(ProductServiceErrorCode.FORBIDDEN);
        }
        if (response == null) {
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
        if (response.getCode() == ProductServiceErrorCode.UNAUTHORIZED.getCode()) {
            throw new BizException(ProductServiceErrorCode.UNAUTHORIZED);
        }
        if (response.getCode() == ProductServiceErrorCode.FORBIDDEN.getCode()) {
            throw new BizException(ProductServiceErrorCode.FORBIDDEN);
        }
        if (response.getCode() != ProductServiceErrorCode.SUCCESS.getCode()) {
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
        SellerResponse seller = response.getData();
        return seller != null
                && Objects.equals(accountId, seller.getAccountId())
                && Objects.equals(CommonStatusEnum.ENABLED.getCode(), seller.getStatus());
    }
}
