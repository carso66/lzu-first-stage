package com.xingyun.training.pay.infrastructure.port.rpc.user;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.client.facade.AccountFacade;
import com.xingyun.training.user.client.facade.BuyerFacade;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * <p> @description 通过用户服务 Feign 契约读取买家和账号详情并归一化错误。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Component
@RequiredArgsConstructor
public class UserProxy {

    private final BuyerFacade buyerFacade;
    private final AccountFacade accountFacade;

    /** 查询买家详情。 */
    public BuyerResponse getBuyer(Long buyerId) {
        return read(() -> buyerFacade.detail(buyerId), UserServiceErrorCode.BUYER_NOT_FOUND);
    }

    /** 查询实时账号详情。 */
    public AccountResponse getAccount(Long accountId) {
        return read(() -> accountFacade.detail(accountId), UserServiceErrorCode.ACCOUNT_NOT_FOUND);
    }

    private <T> T read(Supplier<ApiResponse<T>> request, UserServiceErrorCode missing) {
        ApiResponse<T> response;
        try {
            response = request.get();
        } catch (FeignException.NotFound exception) {
            throw new BizException(PayServiceErrorCode.FORBIDDEN);
        } catch (FeignException exception) {
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }

        if (response != null && (response.getCode() == missing.getCode()
                || response.getCode() == UserServiceErrorCode.NOT_FOUND.getCode())) {
            throw new BizException(PayServiceErrorCode.FORBIDDEN);
        }
        if (response == null || response.getCode() != UserServiceErrorCode.SUCCESS.getCode()
                || response.getData() == null) {
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
        return response.getData();
    }
}
