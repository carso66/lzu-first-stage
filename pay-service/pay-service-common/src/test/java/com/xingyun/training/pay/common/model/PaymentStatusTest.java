package com.xingyun.training.pay.common.model;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description PaymentStatus.from(String) 纯单测：合法值精确匹配，非法值统一 400 PARAM_ERROR。
 *
 * @author : 训练项目组
 * @date : 2026-12-23
 **/
class PaymentStatusTest {

    @Test
    void from_shouldParseEveryEnumName() {
        for (PaymentStatus status : PaymentStatus.values()) {
            assertEquals(status, PaymentStatus.from(status.name()));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"init", "Success", "UNKNOWN", "", " ", "INIT "})
    void from_shouldRejectUnknownOrNonExactValue(String value) {
        BizException ex = assertThrows(BizException.class, () -> PaymentStatus.from(value));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void from_shouldRejectNull() {
        BizException ex = assertThrows(BizException.class, () -> PaymentStatus.from(null));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }
}
