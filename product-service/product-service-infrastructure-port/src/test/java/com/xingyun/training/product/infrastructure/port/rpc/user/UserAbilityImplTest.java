package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import feign.FeignException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 8.6 只替换外部依赖，保留真实的身份和状态判断。 */
class UserAbilityImplTest {

    private final UserProxy proxy = mock(UserProxy.class);
    private final UserAbilityImpl ability = new UserAbilityImpl(proxy);

    @AfterEach
    void clearLogin() {
        UserContext.clear();
    }

    private void loginAsSeller() {
        UserContext.set(new LoginUser(10L, 3L, "SELLER", "测试卖家"));
    }

    private SellerResponse seller(Long sellerId, Long accountId, Integer status) {
        SellerResponse data = new SellerResponse();
        data.setSellerId(sellerId);
        data.setAccountId(accountId);
        data.setStatus(status);
        return data;
    }

    private void assertRejected(ErrorCode expected) {
        BizException error = assertThrows(BizException.class,
                () -> ability.checkSellerEnabled(10L));
        assertEquals(expected.getCode(), error.getCode());
    }

    @Test
    void shouldQueryBySellerIdAndAllowEnabledOwner() {
        // Arrange 账号 10 对应卖家 3，故意让两个 ID 不相同。
        loginAsSeller();
        when(proxy.detail(3L)).thenReturn(ApiResponse.success(seller(3L, 10L, 1)));

        // Act
        assertDoesNotThrow(() -> ability.checkSellerEnabled(10L));

        // Assert 验证实际发给下游的是卖家 ID。
        verify(proxy).detail(3L);
    }

    @Test
    void shouldRejectAnonymousBeforeCallingProxy() {
        UserContext.clear();
        assertRejected(ErrorCode.UNAUTHORIZED);
        verifyNoInteractions(proxy);
    }

    @Test
    void shouldRejectBuyerBeforeCallingProxy() {
        UserContext.set(new LoginUser(10L, 3L, "BUYER", "测试买家"));
        assertRejected(ErrorCode.FORBIDDEN);
        verifyNoInteractions(proxy);
    }

    @Test
    void shouldRejectAnotherAccountBeforeCallingProxy() {
        UserContext.set(new LoginUser(11L, 3L, "SELLER", "其他卖家"));
        assertRejected(ErrorCode.FORBIDDEN);
        verifyNoInteractions(proxy);
    }

    @Test
    void shouldRejectMissingSellerId() {
        UserContext.set(new LoginUser(10L, null, "SELLER", "测试卖家"));
        assertRejected(ErrorCode.FORBIDDEN);
        verifyNoInteractions(proxy);
    }

    @ParameterizedTest
    @CsvSource({"3,10,0", "4,10,1", "3,11,1"})
    void shouldRejectDisabledOrMismatchedSeller(Long sellerId, Long accountId, int status) {
        loginAsSeller();
        when(proxy.detail(3L)).thenReturn(ApiResponse.success(seller(sellerId, accountId, status)));
        assertRejected(ErrorCode.FORBIDDEN);
        verify(proxy).detail(3L);
    }

    @Test
    void shouldRejectMissingSellerData() {
        loginAsSeller();
        when(proxy.detail(3L)).thenReturn(ApiResponse.success(null));
        assertRejected(ErrorCode.FORBIDDEN);
    }

    @Test
    void shouldTreatNullResponseAsServiceFailure() {
        loginAsSeller();
        when(proxy.detail(3L)).thenReturn(null);
        assertRejected(ErrorCode.INTERNAL_ERROR);
    }

    @ParameterizedTest
    @CsvSource({"401,UNAUTHORIZED", "403,FORBIDDEN", "404,FORBIDDEN", "503,INTERNAL_ERROR"})
    void shouldTranslateHttpFailure(int status, ErrorCode expected) {
        loginAsSeller();
        FeignException failure = mock(FeignException.class);
        when(failure.status()).thenReturn(status);
        when(proxy.detail(3L)).thenThrow(failure);

        assertRejected(expected);
        verify(proxy).detail(3L);
    }

    @ParameterizedTest
    @CsvSource({"401,UNAUTHORIZED", "403,FORBIDDEN", "404,FORBIDDEN", "500,INTERNAL_ERROR"})
    void shouldTranslateBusinessCodeInResponse(int code, ErrorCode expected) {
        loginAsSeller();
        when(proxy.detail(3L)).thenReturn(ApiResponse.error(code, "模拟业务错误"));

        assertRejected(expected);
    }
}