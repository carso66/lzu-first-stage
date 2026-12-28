package com.xingyun.training.user.infrastructure.port.ability.password;

import com.xingyun.training.user.domain.ability.AbilityConstants;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 单元测试：BCryptPasswordAbilityImplTest，按 given/when/then 组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class BCryptPasswordAbilityImplTest {

    private final BCryptPasswordAbilityImpl passwordAbility = new BCryptPasswordAbilityImpl();

    @Test
    void encodeAndMatches() {
        // Arrange: setup
        String raw = "123456";

        // Act: run
        String hash = passwordAbility.encode(raw);

        // Assert: verify（结果断言 + 交互验证）
        assertTrue(passwordAbility.matches(raw, hash));
        assertFalse(passwordAbility.matches("654321", hash));
    }

    @Test
    void shouldReportBcryptProvider() {
        // Arrange & Act
        String provider = passwordAbility.provider();

        // Assert
        assertEquals(AbilityConstants.BCRYPT, provider);
    }
}
