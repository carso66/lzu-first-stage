package com.xingyun.training.user.common.domain.constants;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 单元测试：PhoneConstants.isValid 手机号格式校验。
 *
 * @author : 训练项目组
 * @date : 2026-12-20
 **/
class PhoneConstantsTest {

    @Test
    void shouldAcceptValidMainlandPhone() {
        assertTrue(PhoneConstants.isValid("13800000001"));
        assertTrue(PhoneConstants.isValid("19900000000"));
    }

    @Test
    void shouldRejectInvalidPhone() {
        assertFalse(PhoneConstants.isValid(null));
        assertFalse(PhoneConstants.isValid(""));
        assertFalse(PhoneConstants.isValid("12345"));
        assertFalse(PhoneConstants.isValid("abc123"));
        assertFalse(PhoneConstants.isValid("12800000001"));
        assertFalse(PhoneConstants.isValid("13800000000123456"));
    }
}
