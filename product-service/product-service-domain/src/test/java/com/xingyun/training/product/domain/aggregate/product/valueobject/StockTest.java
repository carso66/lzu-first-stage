package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：Stock 值对象构造与扣减规则。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class StockTest {

    @Test
    void ofAllowsZeroStock() {
        // Act
        Stock stock = Stock.of(0);

        // Assert
        assertEquals(0, stock.getValue());
    }

    @Test
    void ofThrowsWhenValueIsNull() {
        // Act
        BizException exception = assertThrows(BizException.class, () -> Stock.of(null));

        // Assert
        assertEquals(ProductServiceErrorCode.STOCK_INVALID.getCode(), exception.getCode());
    }

    @Test
    void ofThrowsWhenValueIsNegative() {
        // Act
        BizException exception = assertThrows(BizException.class, () -> Stock.of(-1));

        // Assert
        assertEquals(ProductServiceErrorCode.STOCK_INVALID.getCode(), exception.getCode());
    }

    @Test
    void deductReturnsNewStockWithoutMutatingOrigin() {
        // Arrange
        Stock stock = Stock.of(10);

        // Act
        Stock remaining = stock.deduct(3);

        // Assert
        assertEquals(7, remaining.getValue());
        assertEquals(10, stock.getValue());
    }

    @Test
    void deductToZeroIsAllowed() {
        // Act
        Stock remaining = Stock.of(1).deduct(1);

        // Assert
        assertEquals(0, remaining.getValue());
    }

    @Test
    void deductThrowsWhenStockNotEnough() {
        // Act
        BizException exception = assertThrows(BizException.class, () -> Stock.of(1).deduct(2));

        // Assert
        assertEquals(ProductServiceErrorCode.STOCK_NOT_ENOUGH.getCode(), exception.getCode());
    }

    @Test
    void deductThrowsWhenQuantityIsNotPositive() {
        // Act
        BizException exception = assertThrows(BizException.class, () -> Stock.of(5).deduct(0));

        // Assert
        assertEquals(ProductServiceErrorCode.STOCK_INVALID.getCode(), exception.getCode());
    }
}
