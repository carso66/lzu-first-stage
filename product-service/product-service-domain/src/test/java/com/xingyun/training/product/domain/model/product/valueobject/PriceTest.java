package com.xingyun.training.product.domain.model.product.valueobject;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PriceTest {

    @Test
    void shouldCreatePriceWhenValueIsPositive() {
        // Arrange
        Long value = 9900L;

        // Act
        Price price = Price.of(value);

        // Assert
        assertEquals(9900L, price.getValue());
    }

    @Test
    void shouldAcceptOneCent() {
        assertEquals(1L, Price.of(1L).getValue());
    }

    @Test
    void shouldThrowExceptionWhenPriceIsZero() {
        BizException exception = assertThrows(
                BizException.class,
                () -> Price.of(0L)
        );

        assertEquals(ErrorCode.PARAM_ERROR.getCode(),
                exception.getCode());
    }

    @Test
    void shouldThrowExceptionWhenPriceIsNegative() {
        assertThrows(BizException.class,
                () -> Price.of(-1L));
    }

    @Test
    void shouldThrowExceptionWhenPriceIsNull() {
        assertThrows(BizException.class,
                () -> Price.of(null));
    }
}