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
 * <p> @description 验证 SKU 单价的合法边界。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
class PriceTest {

    @Test
    void acceptsOneCent() {
        // Arrange
        Long cents = 1L;

        // Act
        Price price = Price.of(cents);

        // Assert
        assertEquals(cents, price.getCents());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void rejectsInvalidPrice(Long cents) {
        // Arrange
        ProductServiceErrorCode expected = ProductServiceErrorCode.PARAM_ERROR;

        // Act
        BizException exception = assertThrows(BizException.class, () -> Price.of(cents));

        // Assert
        assertEquals(expected.getCode(), exception.getCode());
        assertEquals(expected.getMessage(), exception.getMessage());
    }
}
