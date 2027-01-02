package com.xingyun.training.pay.infrastructure.port.ability.user;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;
import com.xingyun.training.pay.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p> @description 用户能力实现：调用 user-service 并将下游 HTTP 状态翻译为 pay 错误码。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Slf4j
@Service
public class UserAbilityImpl implements UserAbility {

    private final UserProxy userProxy;

    public UserAbilityImpl(UserProxy userProxy) {
        this.userProxy = userProxy;
    }

    @Override
    public BuyerInfo getBuyer(Long buyerId) {
        ApiResponse<BuyerResponse> response;
        try {
            response = userProxy.detail(buyerId);
        } catch (FeignException e) {
            int status = e.status();
            if (status == 401) {
                throw new BizException(PayServiceErrorCode.UNAUTHORIZED);
            }
            if (status == 403) {
                throw new BizException(PayServiceErrorCode.FORBIDDEN);
            }
            if (status == 404) {
                throw new BizException(PayServiceErrorCode.NOT_FOUND);
            }
            log.error("调用 user-service 查询买家失败，buyerId={}, status={}", buyerId, status, e);
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
        BuyerResponse data = response == null ? null : response.getData();
        if (data == null) {
            throw new BizException(PayServiceErrorCode.NOT_FOUND);
        }
        BuyerInfo info = new BuyerInfo();
        info.setBuyerId(data.getBuyerId());
        info.setAccountId(data.getAccountId());
        info.setName(data.getName());
        info.setStatus(data.getStatus());
        return info;
    }
}
