package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.application.facade.domain.impl.SellerDomainFacadeImpl;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import org.apache.catalina.User;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class SellerCmdFacadeImplTest {
    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final SellerDomainFacade sellerDomainFacade = mock(SellerDomainFacade.class);
    private final PasswordAbilityProvider passwordAbilityProvider =
            mock(PasswordAbilityProvider.class);
    private final SellerCmdFacadeImpl facade = new SellerCmdFacadeImpl(
            accountDomainFacade, sellerDomainFacade, passwordAbilityProvider);

    @Test
    void updateStatusAcceptsEnabledAndDisabled() {
        facade.updateStatus(7L, 0);
        facade.updateStatus(7L, 1);

        verify(sellerDomainFacade).updateStatus(7L, UserStatusEnum.DISABLED);
        verify(sellerDomainFacade).updateStatus(7L, UserStatusEnum.ENABLED);
        verifyNoInteractions(accountDomainFacade, passwordAbilityProvider);
    }

    @Test
    void updateStatusRejectUnknownValue() {
        BizException exception = assertThrows(BizException.class,
                () -> facade.updateStatus(7L, 9));

        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), exception.getCode());
        verifyNoInteractions(sellerDomainFacade, accountDomainFacade, passwordAbilityProvider);
    }

    @Test
    void updateStatusRejectsNull() {
        BizException exception = assertThrows(BizException.class,
                () -> facade.updateStatus(7L, null));

        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), exception.getCode());
        verifyNoInteractions(sellerDomainFacade, accountDomainFacade, passwordAbilityProvider);
    }
}

