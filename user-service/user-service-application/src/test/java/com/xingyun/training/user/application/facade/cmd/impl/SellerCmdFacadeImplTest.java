package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.client.domain.request.seller.UpdateSellerRequest;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SellerCmdFacadeImplTest {

    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final SellerDomainFacade sellerDomainFacade = mock(SellerDomainFacade.class);
    private final PasswordAbilityProvider passwordAbilityProvider = mock(PasswordAbilityProvider.class);
    private final PasswordAbility passwordAbility = mock(PasswordAbility.class);
    private final SellerCmdFacadeImpl facade = new SellerCmdFacadeImpl(
            accountDomainFacade, sellerDomainFacade, passwordAbilityProvider);

    @Test
    void shouldCreateSellerAccountAndProfile() {
        // Arrange
        RegisterSellerRequest request = new RegisterSellerRequest();
        request.setAccount("seller01");
        request.setPassword("secret");
        request.setName("Seller");
        request.setPhone("13800000001");
        request.setShopName("Shop");
        Account account = new Account();
        account.setId(21L);
        account.getAccountInfo().setAccountId(21L);
        when(accountDomainFacade.create(any(Account.class))).thenReturn(account);
        when(accountDomainFacade.getByAccount("seller01")).thenReturn(null);
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(passwordAbility.encode("secret")).thenReturn("encoded");
        when(sellerDomainFacade.create(any(Seller.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        SellerResponse response = facade.register(request);

        // Assert
        assertEquals(21L, response.getAccountId());
        assertEquals("Seller", response.getName());
        assertEquals(1, response.getStatus());
        verify(accountDomainFacade).create(any(Account.class));
        verify(sellerDomainFacade).create(any(Seller.class));
        verify(passwordAbility).encode("secret");
    }

    @Test
    void shouldRejectDuplicateAccountBeforeCreatingEitherRecord() {
        // Arrange
        RegisterSellerRequest request = new RegisterSellerRequest();
        request.setAccount("seller01");
        when(accountDomainFacade.getByAccount("seller01")).thenReturn(new Account());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.register(request));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_EXISTS.getCode(), ex.getCode());
        verify(accountDomainFacade, never()).create(any(Account.class));
        verifyNoInteractions(sellerDomainFacade, passwordAbilityProvider);
    }

    @Test
    void shouldRejectInvalidStatus() {
        // Arrange
        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.updateStatus(21L, 7));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
        verify(sellerDomainFacade, never()).updateStatus(any(), any());
    }
}
