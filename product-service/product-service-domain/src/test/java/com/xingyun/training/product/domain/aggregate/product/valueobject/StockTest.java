package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 验证 SKU 库存数量的合法边界。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
class StockTest {

    @Test
    void acceptsZeroStock() {
        // Arrange
        Integer quantity = 0;

        // Act
        Stock stock = Stock.of(quantity);

        // Assert
        assertEquals(quantity, stock.getQuantity());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = -1)
    void rejectsInvalidStock(Integer quantity) {
        // Arrange
        ProductServiceErrorCode expected = ProductServiceErrorCode.PARAM_ERROR;

        // Act
        BizException exception = assertThrows(BizException.class, () -> Stock.of(quantity));

        // Assert
        assertEquals(expected.getCode(), exception.getCode());
        assertEquals(expected.getMessage(), exception.getMessage());
    }
}
