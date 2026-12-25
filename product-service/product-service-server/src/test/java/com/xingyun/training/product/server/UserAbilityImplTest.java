package com.xingyun.training.product.server;

import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.infrastructure.port.ability.user.UserAbilityImpl;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 单元测试：UserAbilityImpl.verifySellerEnabled（role==SELLER + status==1 叠加）。
 */
class UserAbilityImplTest {

    private final UserProxy userProxy = mock(UserProxy.class);
    private final UserAbilityImpl userAbility = new UserAbilityImpl(userProxy);

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void verifySellerEnabledShouldThrowForbiddenWhenRoleIsBuyer() {
        UserContext.set(new LoginUser(1L, 200L, "BUYER", "买家"));

        BizException ex = assertThrows(BizException.class, userAbility::verifySellerEnabled);

        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(userProxy);
    }

    @Test
    void verifySellerEnabledShouldThrowForbiddenWhenSellerDisabled() {
        UserContext.set(new LoginUser(1L, 100L, "SELLER", "卖家"));
        SellerResponse seller = new SellerResponse();
        seller.setStatus(0);
        when(userProxy.detail(100L)).thenReturn(new ApiResponse<>(0, "成功", seller));

        BizException ex = assertThrows(BizException.class, userAbility::verifySellerEnabled);

        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void verifySellerEnabledShouldPassWhenSellerEnabled() {
        UserContext.set(new LoginUser(1L, 100L, "SELLER", "卖家"));
        SellerResponse seller = new SellerResponse();
        seller.setStatus(1);
        when(userProxy.detail(100L)).thenReturn(new ApiResponse<>(0, "成功", seller));

        assertDoesNotThrow(userAbility::verifySellerEnabled);

        verify(userProxy).detail(100L);
    }
}
