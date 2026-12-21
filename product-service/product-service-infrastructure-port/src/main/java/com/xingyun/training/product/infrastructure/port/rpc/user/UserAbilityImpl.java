package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import feign.FeignException;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 用户服务外部能力实现。
 */
@Service
public class UserAbilityImpl implements UserAbility {

    private static final String SELLER_ROLE = "SELLER";

    private final UserProxy userProxy;

    /**
     * 构造器注入用户服务代理。
     */
    public UserAbilityImpl(UserProxy userProxy) {
        this.userProxy = userProxy;
    }

    /**
     * 校验当前账号是否为有效卖家。
     */
    @Override
    public void checkSellerEnabled(Long accountId) {

        // 1. 获取当前登录用户
        LoginUser loginUser = UserContext.get();

        if (loginUser == null
                || loginUser.getAccountId() == null) {

            throw new BizException(ErrorCode.UNAUTHORIZED);
        }

        // 2. 校验账号和角色
        if (!Objects.equals(accountId, loginUser.getAccountId())
                || !SELLER_ROLE.equals(loginUser.getRole())) {

            throw new BizException(ErrorCode.FORBIDDEN);
        }

        // 3. 获取卖家ID
        Long sellerId = loginUser.getUserId();

        if (sellerId == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }

        // 4. 远程查询卖家
        ApiResponse<SellerResponse> response = querySeller(sellerId);

        if (response == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }

        // 5. 校验返回的业务状态
        if (response.getCode() == ErrorCode.UNAUTHORIZED.getCode()) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }

        if (response.getCode() == ErrorCode.FORBIDDEN.getCode()
                || response.getCode() == ErrorCode.NOT_FOUND.getCode()) {

            throw new BizException(ErrorCode.FORBIDDEN);
        }

        if (response.getCode() != ErrorCode.SUCCESS.getCode()) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }

        SellerResponse seller = response.getData();

        // 6. 校验卖家身份和启用状态
        if (seller == null
                || !Objects.equals(sellerId, seller.getSellerId())
                || !Objects.equals(accountId, seller.getAccountId())
                || !Objects.equals(CommonStatus.ENABLED.getCode(), seller.getStatus())) {

            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    /**
     * 调用用户服务并转换 HTTP 异常。
     */
    private ApiResponse<SellerResponse> querySeller(Long sellerId) {

        try {
            return userProxy.detail(sellerId);

        } catch (FeignException e) {

            if (e.status() == 401) {
                throw new BizException(ErrorCode.UNAUTHORIZED);
            }

            if (e.status() == 403 || e.status() == 404) {
                throw new BizException(ErrorCode.FORBIDDEN);
            }

            throw new BizException(
                    ErrorCode.INTERNAL_ERROR,
                    "用户服务调用失败"
            );
        }
    }
}
