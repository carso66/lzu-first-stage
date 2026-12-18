package com.xingyun.training.product.common.enums.category;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 单元测试：CommonStatusTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
class CommonStatusTest {

    @Test
    void shouldReturnEnabledWhenCodeIsOne() {
        Integer code = 1;
        CommonStatus status = CommonStatus.from(code);
        assertEquals(CommonStatus.ENABLED, status);
    }

    @Test
    void shouldReturnDisabledWhenCodeIsZero() {
        Integer code = 0;
        CommonStatus status = CommonStatus.from(code);
        assertEquals(CommonStatus.DISABLED, status);
    }

    @Test
    void shouldReturnDisabledWhenCodeIsNull() {
        Integer code = null;
        CommonStatus status = CommonStatus.from(code);
        assertEquals(CommonStatus.DISABLED, status);
    }

    @Test
    void shouldReturnDisabledWhenCodeIsUnknown() {
        Integer code = 99;
        CommonStatus status = CommonStatus.from(code);
        assertEquals(CommonStatus.DISABLED, status);
    }
}