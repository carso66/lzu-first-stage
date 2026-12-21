package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.client.request.StockDeductRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 单元测试：SkuCmdFacadeImpl（扣减库存），按 AAA 组织。
 */
class SkuCmdFacadeImplTest {

    private final SkuDomainFacade skuDomainFacade = mock(SkuDomainFacade.class);
    private final SkuCmdFacadeImpl facade = new SkuCmdFacadeImpl(skuDomainFacade);

    @Test
    void deductStockShouldDelegate() {
        // Arrange
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(5);
        when(skuDomainFacade.deductStock(1L, 5)).thenReturn(true);

        // Act
        boolean result = facade.deductStock(1L, request);

        // Assert
        assertTrue(result);
        verify(skuDomainFacade).deductStock(1L, 5);
    }
}
