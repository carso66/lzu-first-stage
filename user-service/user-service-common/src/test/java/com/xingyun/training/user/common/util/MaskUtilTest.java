package com.xingyun.training.user.common.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：MaskUtil.maskPhone 手机号脱敏规则。
 *
 * @author : 训练项目组
 * @date : 2026-12-20
 **/
class MaskUtilTest {

    @Test
    void shouldMaskValidPhoneKeepFirst3AndLast4() {
        assertEquals("138****0001", MaskUtil.maskPhone("13800000001"));
    }

    @Test
    void shouldReturnPlaceholderForShortPhone() {
        assertEquals("***", MaskUtil.maskPhone("12345"));
    }

    @Test
    void shouldReturnPlaceholderForInvalidPhone() {
        assertEquals("***", MaskUtil.maskPhone("abc123"));
        assertEquals("***", MaskUtil.maskPhone("notaphone"));
        assertEquals("***", MaskUtil.maskPhone("13800000000123456"));
    }

    @Test
    void shouldReturnNullForNullPhone() {
        assertNull(MaskUtil.maskPhone(null));
    }
}
