package com.xingyun.training.pay.common.model;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

// W3 本轮第 1 步新增。验证正常状态名可以解析，非法输入会抛出参数错误。
// @author 唐荣君
// @date 2026-12-25
class PayStatusTest {

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void parsesOrderStatusByName(OrderStatus expected) {
        // Arrange
        String value = expected.name();

        // Act
        OrderStatus actual = OrderStatus.from(value);

        // Assert
        assertSame(expected, actual);
    }

    @ParameterizedTest
    @EnumSource(PaymentStatus.class)
    void parsesPaymentStatusByName(PaymentStatus expected) {
        // Arrange
        String value = expected.name();

        // Act
        PaymentStatus actual = PaymentStatus.from(value);

        // Assert
        assertSame(expected, actual);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"UNKNOWN", "paid", " PAID "})
    void rejectsInvalidOrderStatus(String value) {
        // Arrange
        int expectedCode = ErrorCode.PARAM_ERROR.getCode();

        // Act
        BizException exception = assertThrows(BizException.class, () -> OrderStatus.from(value));

        // Assert
        assertEquals(expectedCode, exception.getCode());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"UNKNOWN", "success", " SUCCESS "})
    void rejectsInvalidPaymentStatus(String value) {
        // Arrange
        int expectedCode = ErrorCode.PARAM_ERROR.getCode();

        // Act
        BizException exception = assertThrows(BizException.class, () -> PaymentStatus.from(value));

        // Assert
        assertEquals(expectedCode, exception.getCode());
    }
}
