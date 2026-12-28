package com.xingyun.training.user.application.ability;

import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.ability.AbilityConstants;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：PasswordAbilityProviderTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class PasswordAbilityProviderTest {

    @Test
    void shouldReturnBcryptAbilityByDefault() {
        // Arrange
        PasswordAbility bcrypt = ability(AbilityConstants.BCRYPT);
        PasswordAbility argon2 = ability("argon2");
        PasswordAbilityProvider provider = new PasswordAbilityProvider(List.of(argon2, bcrypt));

        // Act
        PasswordAbility actual = provider.getDefault();

        // Assert
        assertSame(bcrypt, actual);
        verify(bcrypt).provider();
    }

    @Test
    void shouldReturnAbilityByProvider() {
        // Arrange
        PasswordAbility bcrypt = ability(AbilityConstants.BCRYPT);
        PasswordAbility argon2 = ability("argon2");
        PasswordAbilityProvider provider = new PasswordAbilityProvider(List.of(bcrypt, argon2));

        // Act
        PasswordAbility actual = provider.get("argon2");

        // Assert
        assertSame(argon2, actual);
        verify(argon2).provider();
    }

    @Test
    void shouldThrowWhenDefaultAbilityIsMissing() {
        // Arrange
        PasswordAbilityProvider provider = new PasswordAbilityProvider(List.of(ability("argon2")));

        // Act
        BizException ex = assertThrows(BizException.class, provider::getDefault);

        // Assert
        assertEquals(UserServiceErrorCode.PASSWORD_ABILITY_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowWhenRequestedAbilityIsMissing() {
        // Arrange
        PasswordAbilityProvider provider = new PasswordAbilityProvider(List.of(ability(AbilityConstants.BCRYPT)));

        // Act
        BizException ex = assertThrows(BizException.class, () -> provider.get("missing"));

        // Assert
        assertEquals(UserServiceErrorCode.PASSWORD_ABILITY_NOT_FOUND.getCode(), ex.getCode());
    }

    private PasswordAbility ability(String providerName) {
        PasswordAbility ability = mock(PasswordAbility.class);
        when(ability.provider()).thenReturn(providerName);
        return ability;
    }
}
