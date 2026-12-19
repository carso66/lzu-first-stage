package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.client.facade.SellerFacade;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import feign.FeignException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * <p> @description 用户服务 Feign 代理异常语义测试：404/401/403/503 与空响应。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class UserProxyTest {

    private final SellerFacade sellerFacade = mock(SellerFacade.class);
    private final UserProxy proxy = new UserProxy(sellerFacade);

    @Test
    void returnsSellerOnSuccessAndNullOnNotFound() {
        SellerResponse seller = new SellerResponse();
        seller.setAccountId(42L);
        when(sellerFacade.detailByAccountId(42L)).thenReturn(new ApiResponse<>(0, "success", seller));
        assertSame(seller, proxy.findSellerByAccountId(42L));

        FeignException notFound = mock(FeignException.class);
        when(notFound.status()).thenReturn(404);
        when(sellerFacade.detailByAccountId(43L)).thenThrow(notFound);
        assertNull(proxy.findSellerByAccountId(43L));

        when(sellerFacade.detailByAccountId(44L)).thenReturn(null);
        assertNull(proxy.findSellerByAccountId(44L));
    }

    @Test
    void preservesUnauthorizedAndForbidden() {
        FeignException unauthorized = mock(FeignException.class);
        when(unauthorized.status()).thenReturn(401);
        when(sellerFacade.detailByAccountId(1L)).thenThrow(unauthorized);
        assertEquals(ProductServiceErrorCode.UNAUTHORIZED.getCode(),
                assertThrows(BizException.class, () -> proxy.findSellerByAccountId(1L)).getCode());

        FeignException forbidden = mock(FeignException.class);
        when(forbidden.status()).thenReturn(403);
        when(sellerFacade.detailByAccountId(2L)).thenThrow(forbidden);
        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(),
                assertThrows(BizException.class, () -> proxy.findSellerByAccountId(2L)).getCode());
    }

    @Test
    void mapsConnectionTimeoutAndServerErrorsToServiceUnavailable() {
        FeignException serverError = mock(FeignException.class);
        when(serverError.status()).thenReturn(500);
        when(sellerFacade.detailByAccountId(1L)).thenThrow(serverError);
        assertEquals(ProductServiceErrorCode.SERVICE_UNAVAILABLE.getCode(),
                assertThrows(BizException.class, () -> proxy.findSellerByAccountId(1L)).getCode());

        FeignException connectionError = mock(FeignException.class);
        when(connectionError.status()).thenReturn(-1);
        when(sellerFacade.detailByAccountId(2L)).thenThrow(connectionError);
        assertEquals(ProductServiceErrorCode.SERVICE_UNAVAILABLE.getCode(),
                assertThrows(BizException.class, () -> proxy.findSellerByAccountId(2L)).getCode());
    }
}
