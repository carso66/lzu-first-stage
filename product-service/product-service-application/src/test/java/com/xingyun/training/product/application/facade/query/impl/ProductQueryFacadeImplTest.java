package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 单元测试：ProductQueryFacadeImpl（详情/分页归一化），按 AAA 组织。
 */
class ProductQueryFacadeImplTest {

    private final ProductDomainFacade productDomainFacade = mock(ProductDomainFacade.class);
    private final ProductQueryFacadeImpl facade = new ProductQueryFacadeImpl(productDomainFacade);

    private Product product() {
        Sku sku = new Sku();
        sku.setId(2L);
        sku.setProductId(1L);
        sku.setSpec("256G 黑");
        sku.setPrice(699900L);
        sku.setStock(10);
        sku.setStatus(1);
        Product product = new Product();
        product.setId(1L);
        product.setName("iPhone 15");
        product.setCategoryId(1L);
        product.setStatus(ProductStatus.DRAFT);
        product.setAttributes(new HashMap<>());
        product.setSkus(List.of(sku));
        return product;
    }

    @Test
    void detailShouldReturnMappedResponse() {
        // Arrange
        when(productDomainFacade.getById(1L)).thenReturn(product());

        // Act
        ProductResponse response = facade.detail(1L);

        // Assert
        assertEquals(1L, response.getId());
        assertEquals("iPhone 15", response.getName());
        assertEquals("DRAFT", response.getStatus());
        assertEquals(1, response.getSkus().size());
        verify(productDomainFacade).getById(1L);
    }

    @Test
    void pageShouldNormalizeAndDelegate() {
        // Arrange
        when(productDomainFacade.page(1, 10, "keyword", null, 1L))
                .thenReturn(PageResult.of(List.of(product()), 1L, 1, 10));

        // Act
        PageResult<ProductResponse> result = facade.page(0, 0, " keyword ", null, 1L);

        // Assert
        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(1, result.getList().size());
        assertEquals("iPhone 15", result.getList().get(0).getName());
        verify(productDomainFacade).page(1, 10, "keyword", null, 1L);
    }

    @Test
    void pageShouldRejectInvalidStatus() {
        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.page(1, 10, null, "FOO", null));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }
}
