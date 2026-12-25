package com.xingyun.training.pay.common.model;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description OrderStatus.from(String) 纯单测：合法值精确匹配，非法值统一 400 PARAM_ERROR。
 *
 * @author : 训练项目组
 * @date : 2026-12-23
 **/
class OrderStatusTest {

    @Test
    void from_shouldParseEveryEnumName() {
        for (OrderStatus status : OrderStatus.values()) {
            assertEquals(status, OrderStatus.from(status.name()));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"created", "Paid", "UNKNOWN", "", " ", "CREATED "})
    void from_shouldRejectUnknownOrNonExactValue(String value) {
        BizException ex = assertThrows(BizException.class, () -> OrderStatus.from(value));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void from_shouldRejectNull() {
        BizException ex = assertThrows(BizException.class, () -> OrderStatus.from(null));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }
}
