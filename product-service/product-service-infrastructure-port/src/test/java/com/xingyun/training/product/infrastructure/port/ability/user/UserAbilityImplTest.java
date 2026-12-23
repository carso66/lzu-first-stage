package com.xingyun.training.product.infrastructure.port.ability.user;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.client.facade.SellerFacade;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 验证卖家资格校验及用户服务代理的响应和异常转换。
 *
 * @author : 李松岩
 * @date : 2026-12-16
 **/
class UserAbilityImplTest {

    /** 账号对应的卖家处于启用状态且卖家 ID 与账号 ID 不同时通过校验。 */
    @Test
    void returnsTrueForEnabledSellerOwnedByAccount() {
        // Arrange
        SellerFacade sellerFacade = mock(SellerFacade.class);
        SellerResponse seller = seller(9L, 42L, 1);
        when(sellerFacade.detailByAccountId(42L)).thenReturn(success(seller));
        UserAbilityImpl ability = new UserAbilityImpl(new UserProxy(sellerFacade));

        // Act
        boolean enabled = ability.isSellerEnabled(42L);

        // Assert
        assertTrue(enabled);
        verify(sellerFacade).detailByAccountId(42L);
    }

    /** 卖家不存在、禁用或账号不匹配时拒绝通过校验。 */
    @Test
    void returnsFalseWhenSellerIsMissingDisabledOrOwnedByAnotherAccount() {
        // Arrange
        SellerFacade sellerFacade = mock(SellerFacade.class);
        when(sellerFacade.detailByAccountId(1L)).thenReturn(success(null));
        when(sellerFacade.detailByAccountId(2L)).thenReturn(success(seller(12L, 2L, 0)));
        when(sellerFacade.detailByAccountId(3L)).thenReturn(success(seller(13L, 99L, 1)));
        when(sellerFacade.detailByAccountId(4L)).thenReturn(success(seller(14L, null, 1)));
        when(sellerFacade.detailByAccountId(5L)).thenReturn(success(seller(15L, 5L, null)));
        UserAbilityImpl ability = new UserAbilityImpl(new UserProxy(sellerFacade));

        // Act
        boolean missing = ability.isSellerEnabled(1L);
        boolean disabled = ability.isSellerEnabled(2L);
        boolean wrongOwner = ability.isSellerEnabled(3L);
        boolean missingOwner = ability.isSellerEnabled(4L);
        boolean missingStatus = ability.isSellerEnabled(5L);

        // Assert
        assertFalse(missing);
        assertFalse(disabled);
        assertFalse(wrongOwner);
        assertFalse(missingOwner);
        assertFalse(missingStatus);
    }

    /** 账号 ID 为空时直接拒绝且不调用用户服务。 */
    @Test
    void doesNotCallUserServiceForMissingAccountId() {
        // Arrange
        SellerFacade sellerFacade = mock(SellerFacade.class);
        UserAbilityImpl ability = new UserAbilityImpl(new UserProxy(sellerFacade));

        // Act
        boolean enabled = ability.isSellerEnabled(null);

        // Assert
        assertFalse(enabled);
        verify(sellerFacade, never()).detailByAccountId(null);
    }

    /** 用户服务报告卖家不存在时返回 false。 */
    @Test
    void returnsFalseWhenUserServiceReportsSellerNotFound() {
        // Arrange
        SellerFacade sellerFacade = mock(SellerFacade.class);
        when(sellerFacade.detailByAccountId(42L)).thenThrow(feignFailure(404));
        UserAbilityImpl ability = new UserAbilityImpl(new UserProxy(sellerFacade));

        // Act
        boolean enabled = ability.isSellerEnabled(42L);

        // Assert
        assertFalse(enabled);
        verify(sellerFacade).detailByAccountId(42L);
    }

    /** 下游服务故障不能被当成卖家不存在。 */
    @Test
    void propagatesRemoteFailure() {
        // Arrange
        SellerFacade sellerFacade = mock(SellerFacade.class);
        FeignException failure = feignFailure(503);
        when(sellerFacade.detailByAccountId(42L)).thenThrow(failure);
        UserAbilityImpl ability = new UserAbilityImpl(new UserProxy(sellerFacade));

        // Act
        FeignException actual = assertThrows(FeignException.class, () -> ability.isSellerEnabled(42L));

        // Assert
        assertSame(failure, actual);
    }

    /** 用户服务返回 401 时传播为未登录业务异常。 */
    @Test
    void throwsUnauthorizedWhenUserServiceRejectsToken() {
        // Arrange
        SellerFacade sellerFacade = mock(SellerFacade.class);
        when(sellerFacade.detailByAccountId(1L)).thenThrow(feignFailure(401));
        when(sellerFacade.detailByAccountId(2L))
                .thenReturn(new ApiResponse<>(401, "未登录或登录已过期", null));
        UserAbilityImpl ability = new UserAbilityImpl(new UserProxy(sellerFacade));

        // Act
        BizException httpUnauthorized = assertThrows(BizException.class, () -> ability.isSellerEnabled(1L));
        BizException bodyUnauthorized = assertThrows(BizException.class, () -> ability.isSellerEnabled(2L));

        // Assert
        assertEquals(ProductServiceErrorCode.UNAUTHORIZED, httpUnauthorized.getErrorCode());
        assertEquals(ProductServiceErrorCode.UNAUTHORIZED, bodyUnauthorized.getErrorCode());
    }

    /** 用户服务返回 403 时传播为无权限业务异常。 */
    @Test
    void throwsForbiddenWhenUserServiceForbidsAccess() {
        // Arrange
        SellerFacade sellerFacade = mock(SellerFacade.class);
        when(sellerFacade.detailByAccountId(1L)).thenThrow(feignFailure(403));
        when(sellerFacade.detailByAccountId(2L))
                .thenReturn(new ApiResponse<>(403, "无权限", null));
        UserAbilityImpl ability = new UserAbilityImpl(new UserProxy(sellerFacade));

        // Act
        BizException httpForbidden = assertThrows(BizException.class, () -> ability.isSellerEnabled(1L));
        BizException bodyForbidden = assertThrows(BizException.class, () -> ability.isSellerEnabled(2L));

        // Assert
        assertEquals(ProductServiceErrorCode.FORBIDDEN, httpForbidden.getErrorCode());
        assertEquals(ProductServiceErrorCode.FORBIDDEN, bodyForbidden.getErrorCode());
    }

    /** 空响应或失败业务码按系统异常处理，不能误用其中的卖家数据。 */
    @Test
    void rejectsMissingOrFailedResponse() {
        // Arrange
        SellerFacade sellerFacade = mock(SellerFacade.class);
        when(sellerFacade.detailByAccountId(1L)).thenReturn(null);
        when(sellerFacade.detailByAccountId(2L))
                .thenReturn(new ApiResponse<>(500, "系统异常", seller(20L, 2L, 1)));
        UserAbilityImpl ability = new UserAbilityImpl(new UserProxy(sellerFacade));

        // Act
        BizException missing = assertThrows(BizException.class, () -> ability.isSellerEnabled(1L));
        BizException failed = assertThrows(BizException.class, () -> ability.isSellerEnabled(2L));

        // Assert
        assertEquals(ProductServiceErrorCode.INTERNAL_ERROR, missing.getErrorCode());
        assertEquals(ProductServiceErrorCode.INTERNAL_ERROR, failed.getErrorCode());
    }

    private ApiResponse<SellerResponse> success(SellerResponse seller) {
        return new ApiResponse<>(0, "成功", seller);
    }

    private FeignException feignFailure(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "/api/sellers/account/42",
                Map.of(), null, StandardCharsets.UTF_8, null);
        Response response = Response.builder().status(status).request(request).build();
        return FeignException.errorStatus("SellerFacade#detailByAccountId", response);
    }

    private SellerResponse seller(Long sellerId, Long accountId, Integer status) {
        SellerResponse seller = new SellerResponse();
        seller.setSellerId(sellerId);
        seller.setAccountId(accountId);
        seller.setStatus(status);
        return seller;
    }
}
