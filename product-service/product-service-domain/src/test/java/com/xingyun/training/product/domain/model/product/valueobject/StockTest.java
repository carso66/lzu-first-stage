package com.xingyun.training.product.domain.model.product.valueobject;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StockTest {

    @Test
    void shouldCreateStockWhenValueIsPositive() {
        Integer value = 10;

        Stock stock = Stock.of(value);

        assertEquals(10, stock.getValue());
    }

    @Test
    void shouldAllowZeroStock() {
        Stock stock = Stock.of(0);

        assertEquals(0, stock.getValue());
    }

    @Test
    void shouldThrowExceptionWhenStockIsNegative() {
        BizException exception = assertThrows(
                BizException.class,
                () -> Stock.of(-1)
        );

        assertEquals(ErrorCode.PARAM_ERROR.getCode(),
                exception.getCode());
    }

    @Test
    void shouldThrowExceptionWhenStockIsNull() {
        assertThrows(BizException.class,
                () -> Stock.of(null));
    }
}