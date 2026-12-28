package com.xingyun.training.pay.application.ability;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.ability.AbilityConstants;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description Product 能力提供者的默认选择和路由测试。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
class ProductAbilityProviderTest {

    @Test
    void shouldSelectDefaultImplementation() {
        // Arrange
        ProductAbility ability = mock(ProductAbility.class);
        when(ability.provider()).thenReturn(AbilityConstants.FEIGN);
        ProductAbilityProvider provider = new ProductAbilityProvider(List.of(ability));

        // Act
        ProductAbility actual = provider.getDefault();

        // Assert
        assertSame(ability, actual);
        verify(ability).provider();
    }

    @Test
    void shouldSelectRequestedImplementation() {
        // Arrange
        ProductAbility first = mock(ProductAbility.class);
        ProductAbility second = mock(ProductAbility.class);
        when(first.provider()).thenReturn(AbilityConstants.FEIGN);
        when(second.provider()).thenReturn("alternate");
        ProductAbilityProvider provider = new ProductAbilityProvider(List.of(first, second));

        // Act
        ProductAbility actual = provider.get("alternate");

        // Assert
        assertSame(second, actual);
        verify(first).provider();
        verify(second).provider();
    }

    @Test
    void shouldRejectUnknownImplementation() {
        // Arrange
        ProductAbility ability = mock(ProductAbility.class);
        when(ability.provider()).thenReturn(AbilityConstants.FEIGN);
        ProductAbilityProvider provider = new ProductAbilityProvider(List.of(ability));

        // Act
        BizException exception = assertThrows(BizException.class, () -> provider.get("unknown"));

        // Assert
        assertEquals(PayServiceErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
        verify(ability).provider();
    }

    @Test
    void shouldRejectMissingDefaultImplementation() {
        // Arrange
        ProductAbilityProvider provider = new ProductAbilityProvider(List.of());

        // Act
        BizException exception = assertThrows(BizException.class, provider::getDefault);

        // Assert
        assertEquals(PayServiceErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
    }
}
