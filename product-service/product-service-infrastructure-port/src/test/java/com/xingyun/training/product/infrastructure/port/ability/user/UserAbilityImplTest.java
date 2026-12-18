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
 * <p> @description 验证卖家资格校验的账号归属、启用状态及空账号边界。
 *
 * @author : 李松岩
 * @date : 2026-12-16
 **/
class UserAbilityImplTest {

    /** 账号对应的卖家处于启用状态时通过校验。 */
    @Test
    void returnsTrueForEnabledSellerOwnedByAccount() {
        // Arrange
        UserProxy userProxy = mock(UserProxy.class);
        SellerResponse seller = seller(42L, 1);
        when(userProxy.findSellerByAccountId(42L)).thenReturn(seller);
        UserAbilityImpl ability = new UserAbilityImpl(userProxy);

        // Act
        boolean enabled = ability.isSellerEnabled(42L);

        // Assert
        assertTrue(enabled);
        verify(userProxy).findSellerByAccountId(42L);
    }

    /** 卖家不存在、禁用或账号不匹配时拒绝通过校验。 */
    @Test
    void returnsFalseWhenSellerIsMissingDisabledOrOwnedByAnotherAccount() {
        // Arrange
        UserProxy userProxy = mock(UserProxy.class);
        when(userProxy.findSellerByAccountId(1L)).thenReturn(null);
        when(userProxy.findSellerByAccountId(2L)).thenReturn(seller(2L, 0));
        when(userProxy.findSellerByAccountId(3L)).thenReturn(seller(99L, 1));
        UserAbilityImpl ability = new UserAbilityImpl(userProxy);

        // Act
        boolean missing = ability.isSellerEnabled(1L);
        boolean disabled = ability.isSellerEnabled(2L);
        boolean wrongOwner = ability.isSellerEnabled(3L);

        // Assert
        assertFalse(missing);
        assertFalse(disabled);
        assertFalse(wrongOwner);
    }

    /** 账号 ID 为空时直接拒绝且不调用用户服务。 */
    @Test
    void doesNotCallUserServiceForMissingAccountId() {
        // Arrange
        UserProxy userProxy = mock(UserProxy.class);
        UserAbilityImpl ability = new UserAbilityImpl(userProxy);

        // Act
        boolean enabled = ability.isSellerEnabled(null);

        // Assert
        assertFalse(enabled);
        verify(userProxy, never()).findSellerByAccountId(null);
    }

    private SellerResponse seller(Long accountId, int status) {
        SellerResponse seller = new SellerResponse();
        seller.setAccountId(accountId);
        seller.setStatus(status);
        return seller;
    }
}
