package com.xingyun.training.product.application.facade;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.application.facade.query.impl.ProductQueryFacadeImpl;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductQueryFacadeTest {
    private final ProductDomainFacade products = mock(ProductDomainFacade.class);
    private final ProductQueryFacadeImpl query = new ProductQueryFacadeImpl(products, mock(SkuDomainFacade.class));

    @Test
    void shouldPassFiltersAndKeepTotalOnEmptyPage() {
        // Arrange
        when(products.page(3, 10, "上衣", ProductStatus.ON, 1L))
                .thenReturn(PageResult.of(List.of(), 18, 3, 10));
        // Act
        var result = query.page(3, 10, "上衣", "ON", 1L);
        // Assert
        assertTrue(result.getList().isEmpty());
        assertEquals(18, result.getTotal());
        assertEquals(3, result.getPage());
        assertEquals(10, result.getSize());
    }

    @Test
    void shouldRefuseUnknownStatusAndInvalidPage() {
        // Arrange
        String invalidStatus = "UNKNOWN";
        // Act
        var status = assertThrows(BizException.class, () -> query.page(1, 10, null, invalidStatus, null));
        var page = assertThrows(BizException.class, () -> query.page(0, 10, null, null, null));
        // Assert
        assertEquals(400, status.getCode());
        assertEquals(400, page.getCode());
        verifyNoInteractions(products);
    }
}
