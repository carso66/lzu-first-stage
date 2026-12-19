package com.xingyun.training.product.infrastructure.port.ability.user;

import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 卖家资格校验：账号归属、启用状态与空账号边界。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class UserAbilityImplTest {

    @Test
    void returnsTrueForEnabledSellerOwnedByAccount() {
        // Arrange
        UserProxy userProxy = mock(UserProxy.class);
        when(userProxy.findSellerByAccountId(42L)).thenReturn(seller(42L, true));
        UserAbilityImpl ability = new UserAbilityImpl(userProxy);

        // Act + Assert
        assertTrue(ability.isSellerEnabled(42L));
        verify(userProxy).findSellerByAccountId(42L);
    }

    @Test
    void returnsFalseWhenMissingDisabledOrWrongOwner() {
        // Arrange
        UserProxy userProxy = mock(UserProxy.class);
        when(userProxy.findSellerByAccountId(1L)).thenReturn(null);
        when(userProxy.findSellerByAccountId(2L)).thenReturn(seller(2L, false));
        when(userProxy.findSellerByAccountId(3L)).thenReturn(seller(99L, true));
        UserAbilityImpl ability = new UserAbilityImpl(userProxy);

        // Act + Assert
        assertFalse(ability.isSellerEnabled(1L));
        assertFalse(ability.isSellerEnabled(2L));
        assertFalse(ability.isSellerEnabled(3L));
    }

    @Test
    void returnsFalseWhenStatusEnabledButEffectiveDisabled() {
        UserProxy userProxy = mock(UserProxy.class);
        SellerResponse seller = seller(42L, false);
        seller.setStatus(1);
        when(userProxy.findSellerByAccountId(42L)).thenReturn(seller);
        UserAbilityImpl ability = new UserAbilityImpl(userProxy);

        assertFalse(ability.isSellerEnabled(42L));
    }

    @Test
    void doesNotCallUserServiceForMissingAccountId() {
        // Arrange
        UserProxy userProxy = mock(UserProxy.class);
        UserAbilityImpl ability = new UserAbilityImpl(userProxy);

        // Act + Assert
        assertFalse(ability.isSellerEnabled(null));
        verify(userProxy, never()).findSellerByAccountId(null);
    }

    private SellerResponse seller(Long accountId, boolean effectiveEnabled) {
        SellerResponse seller = new SellerResponse();
        seller.setAccountId(accountId);
        seller.setStatus(effectiveEnabled ? 1 : 0);
        seller.setEffectiveEnabled(effectiveEnabled);
        return seller;
    }
}
