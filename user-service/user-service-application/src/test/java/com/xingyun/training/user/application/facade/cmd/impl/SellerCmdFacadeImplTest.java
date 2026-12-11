package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** 验证卖家注册查重使用规范化值，冲突时不写入。 */
class SellerCmdFacadeImplTest {

    @Test
    void occupiedPhoneStopsRegistrationBeforeWrites() {
        var accounts = mock(AccountDomainFacade.class);
        var sellers = mock(SellerDomainFacade.class);
        var passwords = mock(PasswordAbilityProvider.class);
        var facade = new SellerCmdFacadeImpl(accounts, sellers, passwords);
        var request = new RegisterSellerRequest();
        request.setAccount(" seller ");
        request.setPhone(" 13800000001 ");
        when(accounts.existsByPhone("13800000001")).thenReturn(true);

        var error = assertThrows(BizException.class, () -> facade.register(request));

        assertEquals(UserServiceErrorCode.PHONE_EXISTS.getCode(), error.getCode());
        verify(accounts).getByAccount("seller");
        verify(accounts, never()).create(any());
        verifyNoInteractions(sellers, passwords);
    }
}
