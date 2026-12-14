package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：AccountDomainFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-14
 **/
class AccountDomainFacadeImplTest {

    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final AccountDomainFacadeImpl facade = new AccountDomainFacadeImpl(accountRepository);

    @Test
    void shouldUpdateStatusAfterAccountExists() {
        // Arrange
        Account account = new Account();
        account.setId(1L);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        // Act
        facade.updateStatus(1L, UserStatusEnum.DISABLED);

        // Assert
        verify(accountRepository).findById(1L);
        verify(accountRepository).updateStatus(1L, UserStatusEnum.DISABLED);
    }

    @Test
    void shouldRejectNullStatusBeforeQueryingAccount() {
        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.updateStatus(1L, null));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), exception.getCode());
        verifyNoInteractions(accountRepository);
    }
}
