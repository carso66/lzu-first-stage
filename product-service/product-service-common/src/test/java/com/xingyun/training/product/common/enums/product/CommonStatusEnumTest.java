package com.xingyun.training.product.common.enums.product;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 验证领域模型使用的启停状态码。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
class CommonStatusEnumTest {

    @ParameterizedTest
    @CsvSource({"0, DISABLED", "1, ENABLED"})
    void parsesKnownStatus(int code, CommonStatusEnum expected) {
        // Arrange
        Integer input = code;

        // Act
        CommonStatusEnum actual = CommonStatusEnum.from(input);

        // Assert
        assertEquals(expected, actual);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {-1, 2})
    void rejectsUnknownStatus(Integer code) {
        // Arrange
        ProductServiceErrorCode expected = ProductServiceErrorCode.PARAM_ERROR;

        // Act
        BizException exception = assertThrows(BizException.class, () -> CommonStatusEnum.from(code));

        // Assert
        assertEquals(expected.getCode(), exception.getCode());
        assertEquals(expected.getMessage(), exception.getMessage());
    }
}
