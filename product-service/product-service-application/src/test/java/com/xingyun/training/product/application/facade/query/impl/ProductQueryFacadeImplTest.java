package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Price;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.Stock;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 商品读门面测试：分页边界、SKU 可售契约状态矩阵。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductQueryFacadeImplTest {

    private final ProductDomainFacade productDomainFacade = mock(ProductDomainFacade.class);
    private final ProductQueryFacadeImpl facade = new ProductQueryFacadeImpl(productDomainFacade);

    @Test
    void pageRejectsOutOfRangeAndPassesValidParameters() {
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class,
                        () -> facade.page(0, 10, null, null, null)).getCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class,
                        () -> facade.page(1, 0, null, null, null)).getCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class,
                        () -> facade.page(1, 101, null, null, null)).getCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class,
                        () -> facade.page(1, 10, null, "UNKNOWN", null)).getCode());
        verify(productDomainFacade, never()).page(anyInt(), anyInt(), any(), any(), any());

        Product product = product(ProductStatus.ON, 1, 5);
        when(productDomainFacade.page(1, 10, "T恤", ProductStatus.ON, 2L))
                .thenReturn(PageResult.of(List.of(product), 1L, 1, 10));
        PageResult<ProductResponse> result = facade.page(1, 10, "T恤", "ON", 2L);
        assertEquals(1L, result.getTotal());
        assertEquals("ON", result.getList().get(0).getStatus());
    }

    @Test
    void skuContractMatrixMatchesAvailabilityAndPreservesRealtimeState() {
        assertSkuContract(ProductStatus.ON, 1, 5, "ON", true);
        assertSkuContract(ProductStatus.ON, 0, 5, "ON", false);
        assertSkuContract(ProductStatus.ON, 1, 0, "ON", false);
        assertSkuContract(ProductStatus.DRAFT, 1, 5, "DRAFT", false);
        assertSkuContract(ProductStatus.OFF, 1, 5, "OFF", false);
    }

    @Test
    void missingSkuReports4201() {
        Product product = product(ProductStatus.ON, 1, 5);
        when(productDomainFacade.getBySkuId(99L)).thenReturn(product);
        assertEquals(ProductServiceErrorCode.SKU_NOT_FOUND.getCode(),
                assertThrows(BizException.class, () -> facade.getSku(99L)).getCode());
    }

    private void assertSkuContract(ProductStatus productStatus, int skuStatus, int stock,
                                   String expectedProductStatus, boolean expectedAvailable) {
        Product product = product(productStatus, skuStatus, stock);
        Sku sku = product.getSkus().get(0);
        when(productDomainFacade.getBySkuId(sku.getId())).thenReturn(product);

        SkuResponse response = facade.getSku(sku.getId());

        assertEquals(expectedProductStatus, response.getProductStatus());
        assertEquals(skuStatus, response.getStatus());
        assertEquals(stock, response.getStock());
        assertEquals(expectedAvailable, response.getAvailable());
        assertFalse(response.getAvailable() == null);
    }

    private Product product(ProductStatus productStatus, int skuStatus, int stock) {
        Product product = new Product();
        product.setId(1L);
        product.setName("T恤");
        product.setCategoryId(2L);
        product.setStatus(productStatus);
        Sku sku = new Sku();
        sku.setId(10L);
        sku.setProductId(1L);
        sku.setSpec("白色 M 码");
        sku.setPrice(Price.of(9900L));
        sku.setStock(Stock.of(stock));
        sku.setStatus(skuStatus);
        product.setSkus(List.of(sku));
        return product;
    }
}
