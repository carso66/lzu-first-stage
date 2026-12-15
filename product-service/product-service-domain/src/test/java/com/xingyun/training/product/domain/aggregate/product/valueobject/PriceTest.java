package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：Price 值对象非法入参与正常构造。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class PriceTest {

    @Test
    void ofReturnsPriceWhenValueIsPositive() {
        // Arrange
        Long value = 1990L;

        // Act
        Price price = Price.of(value);

        // Assert
        assertEquals(1990L, price.getValue());
    }

    @Test
    void ofThrowsWhenValueIsNull() {
        // Act
        BizException exception = assertThrows(BizException.class, () -> Price.of(null));

        // Assert
        assertEquals(ProductServiceErrorCode.PRICE_INVALID.getCode(), exception.getCode());
    }

    @Test
    void ofThrowsWhenValueIsZero() {
        // Act
        BizException exception = assertThrows(BizException.class, () -> Price.of(0L));

        // Assert
        assertEquals(ProductServiceErrorCode.PRICE_INVALID.getCode(), exception.getCode());
    }

    @Test
    void ofThrowsWhenValueIsNegative() {
        // Act
        BizException exception = assertThrows(BizException.class, () -> Price.of(-1L));

        // Assert
        assertEquals(ProductServiceErrorCode.PRICE_INVALID.getCode(), exception.getCode());
    }
}
