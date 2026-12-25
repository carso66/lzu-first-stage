package com.xingyun.training.product.infrastructure.port.ability.user;

import com.xingyun.training.product.application.security.SellerRoleGuard;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p> @description 卖家能力实现：把领域端口适配到跨服务 UserProxy，翻译 user-service 响应。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
@Slf4j
@Service
public class UserAbilityImpl implements UserAbility {

    private final UserProxy userProxy;

    public UserAbilityImpl(UserProxy userProxy) {
        this.userProxy = userProxy;
    }

    @Override
    public void verifySellerEnabled() {
        SellerRoleGuard.assertSeller();
        Long sellerId = UserContext.get().getUserId();
        ApiResponse<SellerResponse> response;
        try {
            response = userProxy.detail(sellerId);
        } catch (FeignException e) {
            // 把 Feign 异常翻译成业务异常，避免落成 500
            if (e.status() == 404) {
                // 卖家不存在 → 统一拒绝发布
                throw new BizException(ProductServiceErrorCode.FORBIDDEN);
            }
            if (e.status() == 401) {
                throw new BizException(ProductServiceErrorCode.UNAUTHORIZED);
            }
            if (e.status() == 403) {
                throw new BizException(ProductServiceErrorCode.FORBIDDEN);
            }
            log.error("调用 user-service 查卖家失败: {}", e.getMessage());
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
        SellerResponse seller = response == null ? null : response.getData();
        // 卖家不存在（data 为空）或状态非启用 → 统一 403
        if (seller == null || seller.getStatus() == null || seller.getStatus() != 1) {
            throw new BizException(ProductServiceErrorCode.FORBIDDEN);
        }
    }
}
