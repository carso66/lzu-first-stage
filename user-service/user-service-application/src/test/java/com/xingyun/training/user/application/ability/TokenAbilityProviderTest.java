package com.xingyun.training.user.application.ability;

import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.ability.AbilityConstants;
import com.xingyun.training.user.domain.ability.token.TokenAbility;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：TokenAbilityProviderTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class TokenAbilityProviderTest {

    @Test
    void shouldReturnJwtAbilityByDefault() {
        // Arrange
        TokenAbility jwt = ability(AbilityConstants.JWT);
        TokenAbility redis = ability("redis");
        TokenAbilityProvider provider = new TokenAbilityProvider(List.of(redis, jwt));

        // Act
        TokenAbility actual = provider.getDefault();

        // Assert
        assertSame(jwt, actual);
        verify(jwt).provider();
    }

    @Test
    void shouldReturnAbilityByProvider() {
        // Arrange
        TokenAbility jwt = ability(AbilityConstants.JWT);
        TokenAbility redis = ability("redis");
        TokenAbilityProvider provider = new TokenAbilityProvider(List.of(jwt, redis));

        // Act
        TokenAbility actual = provider.get("redis");

        // Assert
        assertSame(redis, actual);
        verify(redis).provider();
    }

    @Test
    void shouldThrowWhenDefaultAbilityIsMissing() {
        // Arrange
        TokenAbilityProvider provider = new TokenAbilityProvider(List.of(ability("redis")));

        // Act
        BizException ex = assertThrows(BizException.class, provider::getDefault);

        // Assert
        assertEquals(UserServiceErrorCode.TOKEN_ABILITY_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowWhenRequestedAbilityIsMissing() {
        // Arrange
        TokenAbilityProvider provider = new TokenAbilityProvider(List.of(ability(AbilityConstants.JWT)));

        // Act
        BizException ex = assertThrows(BizException.class, () -> provider.get("missing"));

        // Assert
        assertEquals(UserServiceErrorCode.TOKEN_ABILITY_NOT_FOUND.getCode(), ex.getCode());
    }

    private TokenAbility ability(String providerName) {
        TokenAbility ability = mock(TokenAbility.class);
        when(ability.provider()).thenReturn(providerName);
        return ability;
    }
}
