package com.xingyun.training.product.domain.model.product;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PriceStockTest {
    @Test
    void priceMustBePositiveAndStockMayBeZero() {
        // Arrange
        Price positivePrice = new Price(1);
        Stock zeroStock = new Stock(0);

        // Act
        BizException zeroPriceError = assertThrows(BizException.class, () -> new Price(0));
        BizException negativePriceError = assertThrows(BizException.class, () -> new Price(-1));
        BizException negativeStockError = assertThrows(BizException.class, () -> new Stock(-1));

        // Assert
        assertEquals(1, positivePrice.cents());
        assertEquals(0, zeroStock.quantity());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), zeroPriceError.getCode());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), negativePriceError.getCode());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), negativeStockError.getCode());
    }
}
