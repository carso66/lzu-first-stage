package com.xingyun.training.pay.infrastructure.port.ability.user;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;
import com.xingyun.training.pay.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.client.facade.AccountFacade;
import com.xingyun.training.user.client.facade.BuyerFacade;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 验证买家档案、实时账号状态和上游错误映射。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@ExtendWith(MockitoExtension.class)
class UserAbilityImplTest {

    @Mock
    private BuyerFacade buyerFacade;
    @Mock
    private AccountFacade accountFacade;
    private UserAbilityImpl ability;

    @BeforeEach
    void setUp() {
        ability = new UserAbilityImpl(new UserProxy(buyerFacade, accountFacade));
    }

    @Test
    void readsBuyerAndAccountUsingDifferentIds() {
        // Arrange
        when(buyerFacade.detail(23L)).thenReturn(ok(buyer()));
        AccountResponse account = new AccountResponse();
        account.setAccountId(100L);
        account.setStatus(0);
        when(accountFacade.detail(100L)).thenReturn(ok(account));

        // Act
        BuyerInfo info = ability.getBuyerInfo(23L, 100L);

        // Assert
        assertEquals(23L, info.getBuyerId());
        assertEquals(100L, info.getAccountId());
        assertEquals("买家", info.getName());
        assertEquals(1, info.getStatus());
        assertEquals(0, info.getAccountStatus());
        verify(buyerFacade).detail(23L);
        verify(accountFacade).detail(100L);
    }

    @Test
    void rejectsMissingBuyerWithoutQueryingAccount() {
        // Arrange
        when(buyerFacade.detail(23L)).thenReturn(new ApiResponse<>(
                UserServiceErrorCode.BUYER_NOT_FOUND.getCode(), "买家不存在", null));

        // Act
        BizException error = assertThrows(BizException.class, () -> ability.getBuyerInfo(23L, 100L));

        // Assert
        assertEquals(PayServiceErrorCode.FORBIDDEN, error.getErrorCode());
        verifyNoInteractions(accountFacade);
    }

    @Test
    void rejectsIncompleteAccountResponse() {
        // Arrange
        when(buyerFacade.detail(23L)).thenReturn(ok(buyer()));
        AccountResponse account = new AccountResponse();
        account.setAccountId(100L);
        when(accountFacade.detail(100L)).thenReturn(ok(account));

        // Act
        BizException error = assertThrows(BizException.class, () -> ability.getBuyerInfo(23L, 100L));

        // Assert
        assertEquals(PayServiceErrorCode.INTERNAL_ERROR, error.getErrorCode());
        verify(accountFacade).detail(100L);
    }

    private BuyerResponse buyer() {
        BuyerResponse buyer = new BuyerResponse();
        buyer.setBuyerId(23L);
        buyer.setAccountId(100L);
        buyer.setName("买家");
        buyer.setStatus(1);
        return buyer;
    }

    private <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(0, "success", data);
    }
}
