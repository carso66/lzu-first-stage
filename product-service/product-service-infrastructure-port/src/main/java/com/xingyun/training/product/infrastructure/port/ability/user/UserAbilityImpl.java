package com.xingyun.training.product.infrastructure.port.ability.user;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.constants.AuthConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import com.xingyun.training.product.infrastructure.port.rpc.UserProxy;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.function.Supplier;

/** 核对卖家档案和账号的实时状态。 */
@Component
@RequiredArgsConstructor
public class UserAbilityImpl implements UserAbility {
    private final UserProxy proxy;

    /** 档案必须归属当前账号，档案和账号都必须启用。 */
    @Override
    public void verifySellerEnabled(Long sellerId, Long accountId) {
        if (sellerId == null || accountId == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        var seller = read(() -> proxy.getSeller(sellerId));
        if (!Objects.equals(sellerId, seller.getSellerId()) || !Objects.equals(accountId, seller.getAccountId())
                || !isEnabled(seller.getStatus())) {
            throw new BizException(ErrorCode.FORBIDDEN, "卖家档案不可用或不属于当前账号");
        }
        var account = read(() -> proxy.getAccount(accountId));
        if (!Objects.equals(accountId, account.getAccountId()) || !isEnabled(account.getStatus())
                || !AuthConstants.SELLER_ROLE.equals(account.getRole())) {
            throw new BizException(ErrorCode.FORBIDDEN, "卖家账号不可用");
        }
    }

    private boolean isEnabled(Integer status) {
        return Objects.equals(status, CommonStatus.ENABLED.getCode());
    }

    private <T> T read(Supplier<ApiResponse<T>> request) {
        ApiResponse<T> response;
        try {
            response = request.get();
        } catch (FeignException exception) {
            throw upstreamError(exception.status());
        }
        if (response == null) {
            throw new BizException(ErrorCode.SERVICE_UNAVAILABLE);
        }
        if (response.getCode() != ErrorCode.SUCCESS.getCode()) {
            throw upstreamError(response.getCode());
        }
        if (response.getData() == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return response.getData();
    }

    private BizException upstreamError(int code) {
        return switch (code) {
            case 401 -> new BizException(ErrorCode.UNAUTHORIZED);
            case 403, 404 -> new BizException(ErrorCode.FORBIDDEN);
            default -> new BizException(ErrorCode.SERVICE_UNAVAILABLE);
        };
    }
}
