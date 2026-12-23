package com.xingyun.training.pay.common.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 第 1 步新增错误码的码值单测。
 *
 * @author : 训练项目组
 * @date : 2026-12-23
 **/
class ErrorCodeTest {

    @Test
    void dependencyUnavailable_shouldBe503() {
        assertEquals(503, ErrorCode.DEPENDENCY_UNAVAILABLE.getCode());
    }
}
