package com.xingyun.training.user.domain.aggregate.account.valueobject;

import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：PasswordTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class PasswordTest {

    private final PasswordAbility passwordAbility = mock(PasswordAbility.class);

    @Test
    void shouldMatchWhenAbilityMatches() {
        // Arrange
        Password password = Password.of("hash");
        when(passwordAbility.matches("123456", "hash")).thenReturn(true);

        // Act
        boolean matched = password.matches("123456", passwordAbility);

        // Assert
        assertTrue(matched);
        verify(passwordAbility).matches("123456", "hash");
    }

    @Test
    void shouldNotMatchWhenAbilityRejects() {
        // Arrange
        Password password = Password.of("hash");
        when(passwordAbility.matches("bad", "hash")).thenReturn(false);

        // Act
        boolean matched = password.matches("bad", passwordAbility);

        // Assert
        assertFalse(matched);
        verify(passwordAbility).matches("bad", "hash");
    }

    @Test
    void shouldNotMatchWithoutCallingAbilityWhenHashIsNull() {
        // Arrange
        Password password = new Password();

        // Act
        boolean matched = password.matches("123456", passwordAbility);

        // Assert
        assertFalse(matched);
        verifyNoInteractions(passwordAbility);
    }
}
