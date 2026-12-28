package com.xingyun.training.pay.application.ability;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.ability.AbilityConstants;
import com.xingyun.training.pay.domain.ability.token.TokenAbility;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description Token 能力提供者的默认选择和路由测试。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
class TokenAbilityProviderTest {

    @Test
    void shouldSelectDefaultImplementation() {
        // Arrange
        TokenAbility ability = mock(TokenAbility.class);
        when(ability.provider()).thenReturn(AbilityConstants.JWT);
        TokenAbilityProvider provider = new TokenAbilityProvider(List.of(ability));

        // Act
        TokenAbility actual = provider.getDefault();

        // Assert
        assertSame(ability, actual);
        verify(ability).provider();
    }

    @Test
    void shouldSelectRequestedImplementation() {
        // Arrange
        TokenAbility first = mock(TokenAbility.class);
        TokenAbility second = mock(TokenAbility.class);
        when(first.provider()).thenReturn(AbilityConstants.JWT);
        when(second.provider()).thenReturn("alternate");
        TokenAbilityProvider provider = new TokenAbilityProvider(List.of(first, second));

        // Act
        TokenAbility actual = provider.get("alternate");

        // Assert
        assertSame(second, actual);
        verify(first).provider();
        verify(second).provider();
    }

    @Test
    void shouldRejectUnknownImplementation() {
        // Arrange
        TokenAbility ability = mock(TokenAbility.class);
        when(ability.provider()).thenReturn(AbilityConstants.JWT);
        TokenAbilityProvider provider = new TokenAbilityProvider(List.of(ability));

        // Act
        BizException exception = assertThrows(BizException.class, () -> provider.get("unknown"));

        // Assert
        assertEquals(PayServiceErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
        verify(ability).provider();
    }

    @Test
    void shouldRejectMissingDefaultImplementation() {
        // Arrange
        TokenAbilityProvider provider = new TokenAbilityProvider(List.of());

        // Act
        BizException exception = assertThrows(BizException.class, provider::getDefault);

        // Assert
        assertEquals(PayServiceErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
    }
}
