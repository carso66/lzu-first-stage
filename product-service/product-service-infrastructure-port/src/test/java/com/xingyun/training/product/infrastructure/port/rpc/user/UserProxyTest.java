package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.valueobject.SellerInfo;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.client.facade.SellerFacade;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：UserProxy 的响应归一（成功 / 业务失败 / 空数据）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class UserProxyTest {

    private final SellerFacade sellerFacade = mock(SellerFacade.class);
    private final UserProxy userProxy = new UserProxy(sellerFacade);

    @Test
    void returnsSellerWhenDownstreamSucceeds() {
        // Arrange
        SellerResponse response = new SellerResponse();
        response.setSellerId(7L);
        response.setStatus(1);
        when(sellerFacade.detail(7L)).thenReturn(new ApiResponse<>(0, "success", response));

        // Act
        SellerInfo seller = userProxy.querySeller(7L);

        // Assert
        assertEquals(7L, seller.getSellerId());
        assertEquals(1, seller.getStatus());
    }

    @Test
    void failsWhenDownstreamCodeIsNotSuccess() {
        // Arrange
        when(sellerFacade.detail(7L)).thenReturn(new ApiResponse<>(3001, "卖家不存在", null));

        // Act
        BizException exception = assertThrows(BizException.class, () -> userProxy.querySeller(7L));

        // Assert
        assertEquals(ProductServiceErrorCode.SELLER_UNAVAILABLE.getCode(), exception.getCode());
    }

    @Test
    void failsWhenDataIsNull() {
        // Arrange
        when(sellerFacade.detail(7L)).thenReturn(new ApiResponse<>(0, "success", null));

        // Act
        BizException exception = assertThrows(BizException.class, () -> userProxy.querySeller(7L));

        // Assert
        assertEquals(ProductServiceErrorCode.SELLER_UNAVAILABLE.getCode(), exception.getCode());
    }

    @Test
    void failsWhenResponseIsNull() {
        // Arrange
        when(sellerFacade.detail(7L)).thenReturn(null);

        // Act
        BizException exception = assertThrows(BizException.class, () -> userProxy.querySeller(7L));

        // Assert
        assertEquals(ProductServiceErrorCode.SELLER_UNAVAILABLE.getCode(), exception.getCode());
    }
}
