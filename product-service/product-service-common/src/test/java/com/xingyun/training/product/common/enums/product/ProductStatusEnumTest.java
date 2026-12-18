package com.xingyun.training.product.common.enums.product;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 验证商品上下架状态解析。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
class ProductStatusEnumTest {

    @ParameterizedTest
    @EnumSource(ProductStatusEnum.class)
    void parsesProductStatus(ProductStatusEnum expected) {
        // Arrange
        String code = expected.name();

        // Act
        ProductStatusEnum actual = ProductStatusEnum.from(code);

        // Assert
        assertEquals(expected, actual);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "UNKNOWN"})
    void rejectsUnknownStatus(String code) {
        // Arrange
        ProductServiceErrorCode expected = ProductServiceErrorCode.PARAM_ERROR;

        // Act
        BizException exception = assertThrows(BizException.class, () -> ProductStatusEnum.from(code));

        // Assert
        assertEquals(expected, exception.getErrorCode());
    }
}
