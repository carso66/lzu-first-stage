package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 验证卖家注册和启停的前置校验。
 *
 * @author : 李松岩
 * @date : 2026-12-10
 **/
class SellerCmdFacadeImplTest {

    private final AccountDomainFacade accounts = mock(AccountDomainFacade.class);
    private final SellerDomainFacade sellers = mock(SellerDomainFacade.class);
    private final PasswordAbilityProvider passwords = mock(PasswordAbilityProvider.class);
    private final SellerCmdFacadeImpl facade = new SellerCmdFacadeImpl(accounts, sellers, passwords);

    @Test
    void duplicateNormalizedAccountStopsRegistrationBeforeAnyWrite() {
        // Arrange
        RegisterSellerRequest request = new RegisterSellerRequest();
        request.setAccount(" seller01 ");
        when(accounts.getByAccount("seller01")).thenReturn(new Account());

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.register(request));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_EXISTS.getCode(), error.getCode());
        verify(accounts).getByAccount("seller01");
        verify(accounts, never()).create(any(Account.class));
        verifyNoInteractions(sellers, passwords);
    }

    @Test
    void invalidStatusDoesNotReachTheDomainFacade() {
        // Arrange
        int invalidStatus = 2;

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.updateStatus(7L, invalidStatus));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), error.getCode());
        verifyNoInteractions(sellers);
    }
}
