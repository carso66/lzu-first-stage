package com.xingyun.training.user.common.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：MaskUtilTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class MaskUtilTest {

    @Test
    void shouldMaskMiddleDigitsKeepingPrefixAndSuffix() {
        // Arrange
        String phone = "13800000001";

        // Act
        String masked = MaskUtil.maskPhone(phone);

        // Assert
        assertEquals("138****0001", masked);
    }

    @Test
    void shouldMaskPhoneAtMinimumLength() {
        // Arrange
        String phone = "1234567";

        // Act
        String masked = MaskUtil.maskPhone(phone);

        // Assert
        assertEquals("123****4567", masked);
    }

    @Test
    void shouldReturnOriginalPhoneWhenShorterThanMinimumLength() {
        // Arrange
        String phone = "123456";

        // Act
        String masked = MaskUtil.maskPhone(phone);

        // Assert
        assertEquals("123456", masked);
    }

    @Test
    void shouldReturnNullWhenPhoneIsNull() {
        // Arrange
        String phone = null;

        // Act
        String masked = MaskUtil.maskPhone(phone);

        // Assert
        assertNull(masked);
    }
}
