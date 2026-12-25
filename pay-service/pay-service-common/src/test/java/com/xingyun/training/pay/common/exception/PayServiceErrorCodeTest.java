package com.xingyun.training.pay.common.exception;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 验证既有错误码与业务异常提示保持兼容。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
class PayServiceErrorCodeTest {

    @ParameterizedTest
    @CsvSource({
            "SUCCESS, 0, 成功",
            "PARAM_ERROR, 400, 参数错误",
            "UNAUTHORIZED, 401, 未登录或登录已过期",
            "FORBIDDEN, 403, 无权限",
            "NOT_FOUND, 404, 资源不存在",
            "CONFLICT, 409, 资源冲突",
            "INTERNAL_ERROR, 500, 系统异常",
            "ORDER_NOT_FOUND, 5001, 订单不存在",
            "PAYMENT_NOT_FOUND, 5101, 支付单不存在",
            "STOCK_NOT_ENOUGH, 5102, 库存不足",
            "DUPLICATE_PAY, 5103, 重复支付",
            "INVALID_STATUS, 5104, 非法状态"
    })
    void shouldPreservePublishedError(String name, int code, String message) {
        // Arrange
        PayServiceErrorCode errorCode = PayServiceErrorCode.valueOf(name);

        // Act
        BizException exception = new BizException(errorCode);

        // Assert
        assertEquals(code, errorCode.getCode());
        assertEquals(message, errorCode.getMessage());
        assertEquals(code, exception.getCode());
        assertEquals(message, exception.getMessage());
    }
}
