package com.xingyun.training.user.common.enums.buyer;

import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：CooperationStatusEnumTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class CooperationStatusEnumTest {

    private static final int INVALID_CODE = 99;

    @Test
    void shouldReturnInProgressWhenCodeIsOne() {
        // Arrange
        Integer code = CooperationStatusEnum.IN_PROGRESS.getCode();

        // Act
        CooperationStatusEnum status = CooperationStatusEnum.from(code);

        // Assert
        assertEquals(CooperationStatusEnum.IN_PROGRESS, status);
        assertEquals(1, status.getCode());
    }

    @Test
    void shouldReturnTerminatedWhenCodeIsTwo() {
        // Arrange
        Integer code = CooperationStatusEnum.TERMINATED.getCode();

        // Act
        CooperationStatusEnum status = CooperationStatusEnum.from(code);

        // Assert
        assertEquals(CooperationStatusEnum.TERMINATED, status);
        assertEquals(2, status.getCode());
    }

    @Test
    void shouldReturnNullWhenCodeIsNull() {
        // Arrange
        Integer code = null;

        // Act
        CooperationStatusEnum status = CooperationStatusEnum.from(code);

        // Assert
        assertNull(status);
    }

    @Test
    void shouldThrowCooperationStatusInvalidWhenCodeIsUnknown() {
        // Arrange
        Integer code = INVALID_CODE;

        // Act
        BizException ex = assertThrows(BizException.class, () -> CooperationStatusEnum.from(code));

        // Assert
        assertEquals(UserServiceErrorCode.COOPERATION_STATUS_INVALID.getCode(), ex.getCode());
    }
}
