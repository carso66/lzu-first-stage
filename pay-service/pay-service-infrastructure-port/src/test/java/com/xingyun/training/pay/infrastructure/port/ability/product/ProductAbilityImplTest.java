package com.xingyun.training.pay.infrastructure.port.ability.product;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import com.xingyun.training.pay.infrastructure.port.rpc.product.ProductProxy;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.request.StockRestoreRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.common.api.ApiResponse;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 验证商品能力的查询复用、响应映射和库存写入边界。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@ExtendWith(MockitoExtension.class)
class ProductAbilityImplTest {

    @Mock
    private ProductFacade facade;
    private ProductAbilityImpl ability;

    @BeforeEach
    void setUp() {
        ability = new ProductAbilityImpl(new ProductProxy(facade, new ObjectMapper()));
    }

    @Test
    void loadsSharedProductOnceAndMapsEachSku() {
        // Arrange
        when(facade.getSku(11L)).thenReturn(ok(sku(11L, 1000L)));
        when(facade.getSku(12L)).thenReturn(ok(sku(12L, 2500L)));
        ProductResponse product = new ProductResponse();
        product.setId(8L);
        product.setName("成交商品");
        product.setStatus("ON");
        when(facade.detail(8L)).thenReturn(ok(product));

        // Act
        Map<Long, SkuInfo> result = ability.getSkus(List.of(11L, 12L, 11L));

        // Assert
        assertEquals(List.of(11L, 12L), List.copyOf(result.keySet()));
        assertEquals(11L, result.get(11L).getSkuId());
        assertEquals(8L, result.get(11L).getProductId());
        assertEquals("成交商品", result.get(11L).getProductName());
        assertEquals(SkuInfo.PRODUCT_ON_SHELF, result.get(11L).getProductStatus());
        assertEquals(2500L, result.get(12L).getPrice());
        assertEquals(4, result.get(12L).getStock());
        assertEquals(1, result.get(12L).getStatus());
        verify(facade).getSku(11L);
        verify(facade).getSku(12L);
        verify(facade).detail(8L);
    }

    @Test
    void rejectsInvalidInputWithoutCallingUpstream() {
        // Arrange
        List<Long> empty = List.of();

        // Act
        Map<Long, SkuInfo> result = ability.getSkus(empty);
        BizException invalid = assertThrows(BizException.class, () -> ability.restoreStock(11L, 0, "ORD-TEST_11"));

        // Assert
        assertTrue(result.isEmpty());
        assertEquals(PayServiceErrorCode.PARAM_ERROR, invalid.getErrorCode());
        verifyNoInteractions(facade);
    }

    @ParameterizedTest
    @ValueSource(strings = {"DRAFT", "OFF"})
    void mapsProductsUnavailableForSale(String status) {
        // Arrange
        when(facade.getSku(11L)).thenReturn(ok(sku(11L, 1000L)));
        ProductResponse product = new ProductResponse();
        product.setId(8L);
        product.setName("成交商品");
        product.setStatus(status);
        when(facade.detail(8L)).thenReturn(ok(product));

        // Act
        SkuInfo info = ability.getSkus(List.of(11L)).get(11L);

        // Assert
        assertEquals(SkuInfo.PRODUCT_NOT_ON_SHELF, info.getProductStatus());
    }

    @Test
    void rejectsUnknownProductStatus() {
        // Arrange
        when(facade.getSku(11L)).thenReturn(ok(sku(11L, 1000L)));
        ProductResponse product = new ProductResponse();
        product.setId(8L);
        product.setName("成交商品");
        product.setStatus("UNKNOWN");
        when(facade.detail(8L)).thenReturn(ok(product));

        // Act
        BizException error = assertThrows(BizException.class, () -> ability.getSkus(List.of(11L)));

        // Assert
        assertEquals(PayServiceErrorCode.INTERNAL_ERROR, error.getErrorCode());
    }

    @Test
    void mapsMissingSkuAndRejectsMismatchedResponse() {
        // Arrange
        when(facade.getSku(11L)).thenThrow(httpError(404, "{}"));
        when(facade.getSku(12L)).thenReturn(ok(sku(13L, 1000L)));

        // Act
        BizException missing = assertThrows(BizException.class, () -> ability.getSkus(List.of(11L)));
        BizException mismatch = assertThrows(BizException.class, () -> ability.getSkus(List.of(12L)));

        // Assert
        assertEquals(PayServiceErrorCode.PARAM_ERROR, missing.getErrorCode());
        assertEquals(PayServiceErrorCode.INTERNAL_ERROR, mismatch.getErrorCode());
    }

    @Test
    void sendsSeparateStockRequestsUsingClientContracts() {
        // Arrange
        StockDeductRequest deduct = new StockDeductRequest();
        deduct.setQuantity(2);
        deduct.setDeductRequestId("ORD-TEST_11");
        StockRestoreRequest restore = new StockRestoreRequest();
        restore.setQuantity(2);
        restore.setDeductRequestId("ORD-TEST_11");
        when(facade.deductStock(11L, deduct)).thenReturn(ok(true));
        when(facade.restoreStock(11L, restore)).thenReturn(ok(true));

        // Act
        ability.deductStock(11L, 2, "ORD-TEST_11");
        ability.restoreStock(11L, 2, "ORD-TEST_11");

        // Assert
        verify(facade).deductStock(11L, deduct);
        verify(facade).restoreStock(11L, restore);
    }

    @ParameterizedTest
    @CsvSource({"4202, STOCK_NOT_ENOUGH", "409, INTERNAL_ERROR"})
    void mapsOnlyStockConflictToStockNotEnough(int code, PayServiceErrorCode expected) {
        // Arrange
        when(facade.deductStock(eq(11L), any())).thenThrow(httpError(409, "{\"code\":" + code + "}"));

        // Act
        BizException error = assertThrows(BizException.class, () -> ability.deductStock(11L, 2, "ORD-TEST_11"));

        // Assert
        assertEquals(expected, error.getErrorCode());
        verify(facade).deductStock(eq(11L), any());
    }

    @Test
    void failsIfRestoreIsNotConfirmed() {
        // Arrange
        when(facade.restoreStock(eq(11L), any())).thenReturn(ok(false));
        when(facade.restoreStock(eq(12L), any())).thenThrow(httpError(503, "{}"));

        // Act
        BizException rejected = assertThrows(BizException.class, () -> ability.restoreStock(11L, 2, "ORD-TEST_11"));
        BizException unavailable = assertThrows(BizException.class, () -> ability.restoreStock(12L, 2, "ORD-TEST_11"));

        // Assert
        assertEquals(PayServiceErrorCode.INTERNAL_ERROR, rejected.getErrorCode());
        assertEquals(PayServiceErrorCode.INTERNAL_ERROR, unavailable.getErrorCode());
        verify(facade).restoreStock(eq(11L), any());
        verify(facade).restoreStock(eq(12L), any());
    }

    private SkuResponse sku(long id, long price) {
        SkuResponse sku = new SkuResponse();
        sku.setId(id);
        sku.setProductId(8L);
        sku.setPrice(price);
        sku.setStock(4);
        sku.setStatus(1);
        return sku;
    }

    private <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(0, "success", data);
    }

    private FeignException httpError(int status, String body) {
        Request request = Request.create(Request.HttpMethod.POST, "http://localhost", Map.of(), null,
                StandardCharsets.UTF_8, null);
        return FeignException.errorStatus("ProductFacade", Response.builder().status(status)
                .request(request).body(body, StandardCharsets.UTF_8).build());
    }
}
