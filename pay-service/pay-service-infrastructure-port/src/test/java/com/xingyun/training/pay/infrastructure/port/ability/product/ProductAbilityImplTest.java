package com.xingyun.training.pay.infrastructure.port.ability.product;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import com.xingyun.training.pay.infrastructure.port.rpc.product.ProductProxy;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.request.StockRestoreRequest;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import feign.FeignException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 商品能力实现单元测试（Mockito，不启动 Spring）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class ProductAbilityImplTest {

    private final ProductProxy productProxy = mock(ProductProxy.class);
    private final ProductAbilityImpl productAbility = new ProductAbilityImpl(productProxy);

    private static FeignException feignException(int status) {
        FeignException e = mock(FeignException.class);
        when(e.status()).thenReturn(status);
        return e;
    }

    @Test
    void getSku_shouldMapSkuInfo() {
        SkuResponse dto = new SkuResponse();
        dto.setId(300L);
        dto.setProductId(400L);
        dto.setProductName("iPhone 15");
        dto.setSpec("256G");
        dto.setPrice(5000L);
        dto.setStock(10);
        dto.setStatus(1);
        when(productProxy.getSku(300L)).thenReturn(new ApiResponse<>(0, "成功", dto));

        SkuInfo info = productAbility.getSku(300L);

        assertEquals(300L, info.getSkuId());
        assertEquals(400L, info.getProductId());
        assertEquals("iPhone 15", info.getProductName());
        assertEquals("256G", info.getSpec());
        assertEquals(5000L, info.getPrice());
        assertEquals(10, info.getStock());
        assertEquals(1, info.getStatus());
        verify(productProxy).getSku(300L);
    }

    @Test
    void getSku_shouldTranslate404ToNotFound() {
        doThrow(feignException(404)).when(productProxy).getSku(300L);

        BizException ex = assertThrows(BizException.class, () -> productAbility.getSku(300L));

        assertEquals(404, ex.getCode());
    }

    @Test
    void getSku_shouldTranslateOtherToInternalError() {
        doThrow(feignException(502)).when(productProxy).getSku(300L);

        BizException ex = assertThrows(BizException.class, () -> productAbility.getSku(300L));

        assertEquals(500, ex.getCode());
    }

    @Test
    void deductStock_shouldSucceedWhenDataTrue() {
        when(productProxy.deductStock(anyLong(), any(StockDeductRequest.class)))
                .thenReturn(new ApiResponse<>(0, "成功", true));

        assertDoesNotThrow(() -> productAbility.deductStock(300L, 2, "O001"));

        verify(productProxy).deductStock(anyLong(), any(StockDeductRequest.class));
    }

    @Test
    void deductStock_shouldThrowStockNotEnoughWhenDataFalse() {
        when(productProxy.deductStock(anyLong(), any(StockDeductRequest.class)))
                .thenReturn(new ApiResponse<>(0, "成功", false));

        BizException ex = assertThrows(BizException.class,
                () -> productAbility.deductStock(300L, 2, "O001"));

        assertEquals(5102, ex.getCode());
    }

    @Test
    void deductStock_shouldThrowStockNotEnoughOn409() {
        doThrow(feignException(409)).when(productProxy).deductStock(anyLong(), any(StockDeductRequest.class));

        BizException ex = assertThrows(BizException.class,
                () -> productAbility.deductStock(300L, 2, "O001"));

        assertEquals(5102, ex.getCode());
    }

    @Test
    void restoreStock_shouldSucceedWhenDataTrue() {
        when(productProxy.restoreStock(anyLong(), any(StockRestoreRequest.class)))
                .thenReturn(new ApiResponse<>(0, "成功", true));

        assertDoesNotThrow(() -> productAbility.restoreStock(300L, 2, "O001"));
    }

    @Test
    void restoreStock_shouldThrowInternalErrorWhenDataFalse() {
        when(productProxy.restoreStock(anyLong(), any(StockRestoreRequest.class)))
                .thenReturn(new ApiResponse<>(0, "成功", false));

        BizException ex = assertThrows(BizException.class,
                () -> productAbility.restoreStock(300L, 2, "O001"));

        assertEquals(500, ex.getCode());
    }
}
