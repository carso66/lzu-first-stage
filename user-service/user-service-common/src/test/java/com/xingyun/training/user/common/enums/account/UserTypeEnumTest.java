package com.xingyun.training.user.common.enums.account;

import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：UserTypeEnumTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class UserTypeEnumTest {

    @Test
    void shouldParseBuyerIgnoringCaseAndWhitespace() {
        // Arrange
        String value = " buyer ";

        // Act
        UserTypeEnum role = UserTypeEnum.from(value);

        // Assert
        assertEquals(UserTypeEnum.BUYER, role);
    }

    @Test
    void shouldParseSeller() {
        // Arrange
        String value = "SELLER";

        // Act
        UserTypeEnum role = UserTypeEnum.from(value);

        // Assert
        assertEquals(UserTypeEnum.SELLER, role);
    }

    @Test
    void shouldRejectNullOrBlankValue() {
        // Arrange
        String nullValue = null;
        String blankValue = "   ";

        // Act
        BizException nullEx = assertThrows(BizException.class, () -> UserTypeEnum.from(nullValue));
        BizException blankEx = assertThrows(BizException.class, () -> UserTypeEnum.from(blankValue));

        // Assert
        assertEquals(UserServiceErrorCode.ROLE_INVALID.getCode(), nullEx.getCode());
        assertEquals(UserServiceErrorCode.ROLE_INVALID.getCode(), blankEx.getCode());
    }

    @Test
    void shouldRejectUnknownValue() {
        // Arrange
        String value = "ADMIN";

        // Act
        BizException ex = assertThrows(BizException.class, () -> UserTypeEnum.from(value));

        // Assert
        assertEquals(UserServiceErrorCode.ROLE_INVALID.getCode(), ex.getCode());
    }
}
