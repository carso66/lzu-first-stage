package com.xingyun.training.pay.common.enums.payment;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 验证PaymentStatusEnum精确解析及非法参数错误码。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
class PaymentStatusEnumTest {

    @ParameterizedTest
    @EnumSource(PaymentStatusEnum.class)
    void shouldParseEveryDefinedCode(PaymentStatusEnum expected) {
        // Arrange
        String code = expected.name();

        // Act
        PaymentStatusEnum actual = PaymentStatusEnum.from(code);

        // Assert
        assertSame(expected, actual);
        assertEquals(code, actual.getCode());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"UNKNOWN", "created", " CREATED ", " "})
    void shouldRejectInvalidCode(String code) {
        // Arrange
        PayServiceErrorCode expected = PayServiceErrorCode.PARAM_ERROR;

        // Act
        BizException exception = assertThrows(BizException.class, () -> PaymentStatusEnum.from(code));

        // Assert
        assertEquals(expected.getCode(), exception.getCode());
        assertEquals(expected.getMessage(), exception.getMessage());
    }
}
