package com.xingyun.training.product.application.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.application.converter.ProductRequestConverter;
import com.xingyun.training.product.application.converter.ProductVOConverter;
import com.xingyun.training.product.application.domain.request.product.StockDeductRequestVO;
import com.xingyun.training.product.application.domain.response.product.SkuResponseVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * 真实静态MapStruct与Controller契约测试；只Mock client门面，HTTP鉴权另由集成验证。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
class ProductSkuHttpContractTest {
    /** 请求复制为独立对象，保留最大数量和null，不隐式补1或纠正非法值。 */
    @Test
    void requestConverterCopiesQuantityAndPreservesNull() {
        StockDeductRequestVO vo = new StockDeductRequestVO();
        vo.setQuantity(Integer.MAX_VALUE);
        StockDeductRequest request = ProductRequestConverter.INSTANCE.toStockDeductRequest(vo);
        assertEquals(Integer.MAX_VALUE, request.getQuantity());
        request.setQuantity(1);
        assertEquals(Integer.MAX_VALUE, vo.getQuantity());
        assertNull(ProductRequestConverter.INSTANCE.toStockDeductRequest(null));
        vo.setQuantity(null);
        assertNull(ProductRequestConverter.INSTANCE.toStockDeductRequest(vo).getQuantity());
    }

    /** 八字段原样复制，尤其不在VO转换层按库存/状态重新计算布尔结果。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void responseConverterCopiesAllFieldsAndKeepsIndependentJsonContract(boolean sellable) {
        SkuResponse response = response(sellable);
        SkuResponseVO vo = ProductVOConverter.INSTANCE.toSkuResponseVO(response);
        assertEquals(response.getId(), vo.getId());
        assertEquals(response.getProductId(), vo.getProductId());
        assertNull(vo.getSpec());
        assertEquals(Long.MAX_VALUE, vo.getPrice());
        assertEquals(Integer.MAX_VALUE, vo.getStock());
        assertEquals(0, vo.getStatus());
        assertEquals("OFF", vo.getProductStatus());
        assertEquals(sellable, vo.isSellable());
        vo.setStock(0);
        assertEquals(Integer.MAX_VALUE, response.getStock());
        JsonNode json = new ObjectMapper().valueToTree(vo);
        Set<String> fields = new HashSet<>();
        json.fieldNames().forEachRemaining(fields::add);
        assertEquals(Set.of("id", "productId", "spec", "price", "stock", "status", "productStatus", "sellable"),
                fields);
        assertTrue(json.path("price").isIntegralNumber());
        assertTrue(json.path("sellable").isBoolean());
        assertNull(ProductVOConverter.INSTANCE.toSkuResponseVO(null));
    }

    /** 查询只转data，原始非默认信封和null data均不能被重写成新的成功信封。 */
    @Test
    void controllerPreservesLookupEnvelopeAndPropagatesFailure() {
        ProductFacade facade = mock(ProductFacade.class);
        InternalSkuController controller = new InternalSkuController(facade);
        SkuResponse response = response(false);
        when(facade.getSku(20L)).thenReturn(new ApiResponse<>(123, "查询结果", response));
        ApiResponse<SkuResponseVO> result = controller.getSku(20L);
        assertEquals(123, result.getCode());
        assertEquals("查询结果", result.getMessage());
        assertEquals(response.getId(), result.getData().getId());
        when(facade.getSku(20L)).thenReturn(new ApiResponse<>(456, "空数据", null));
        assertNull(controller.getSku(20L).getData());
        BizException missing = new BizException(ErrorCode.SKU_NOT_FOUND);
        when(facade.getSku(20L)).thenThrow(missing);
        assertSame(missing, assertThrows(BizException.class, () -> controller.getSku(20L)));
        verify(facade, times(3)).getSku(20L);
        verifyNoMoreInteractions(facade);
    }

    /** 扣减只转换请求并返回同一信封；false或业务异常不能被Controller偷偷替换。 */
    @Test
    void controllerConvertsDeductionRequestAndPreservesResultAndFailure() {
        ProductFacade facade = mock(ProductFacade.class);
        InternalSkuController controller = new InternalSkuController(facade);
        StockDeductRequestVO vo = new StockDeductRequestVO();
        vo.setQuantity(2);
        ApiResponse<Boolean> response = new ApiResponse<>(123, "原始信封", false);
        when(facade.deductStock(eq(20L), any())).thenReturn(response);
        assertSame(response, controller.deductStock(20L, vo));
        ArgumentCaptor<StockDeductRequest> captor = ArgumentCaptor.forClass(StockDeductRequest.class);
        verify(facade).deductStock(eq(20L), captor.capture());
        assertEquals(2, captor.getValue().getQuantity());
        captor.getValue().setQuantity(9);
        assertEquals(2, vo.getQuantity());
        BizException failure = new BizException(ErrorCode.STOCK_NOT_ENOUGH);
        when(facade.deductStock(eq(20L), any())).thenThrow(failure);
        assertSame(failure, assertThrows(BizException.class, () -> controller.deductStock(20L, vo)));
        verify(facade, times(2)).deductStock(eq(20L), any());
        verifyNoMoreInteractions(facade);
    }

    /** 故意传入不一致的业务状态，验证转换器只复制字段而不取代domain的规则。 */
    private SkuResponse response(boolean sellable) {
        SkuResponse response = new SkuResponse();
        response.setId(20L);
        response.setProductId(10L);
        response.setSpec(null);
        response.setPrice(Long.MAX_VALUE);
        response.setStock(Integer.MAX_VALUE);
        response.setStatus(0);
        response.setProductStatus("OFF");
        response.setSellable(sellable);
        return response;
    }
}
