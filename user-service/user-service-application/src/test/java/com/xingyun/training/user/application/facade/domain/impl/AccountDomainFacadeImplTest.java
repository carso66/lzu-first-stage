package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Password;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：AccountDomainFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class AccountDomainFacadeImplTest {

    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final AccountDomainFacadeImpl facade = new AccountDomainFacadeImpl(accountRepository);

    private Account account() {
        Account account = new Account();
        account.setId(1L);
        account.getAccountInfo().setAccountId(1L);
        account.getAccountInfo().setAccount("buyer01");
        account.getAccountInfo().setName("张三");
        account.getAccountInfo().setPhone(Phone.of("13800000001"));
        account.getAccountInfo().setPassword(Password.of("hash"));
        account.getAccountInfo().setStatus(UserStatusEnum.ENABLED);
        account.getAccountInfo().setRole(UserTypeEnum.BUYER);
        return account;
    }

    @Test
    void shouldReturnAccountByAccountName() {
        // Arrange
        Account account = account();
        when(accountRepository.findByAccount("buyer01")).thenReturn(Optional.of(account));

        // Act
        Account result = facade.getByAccount("buyer01");

        // Assert
        assertSame(account, result);
        verify(accountRepository).findByAccount("buyer01");
    }

    @Test
    void shouldReturnNullWhenAccountNameNotFound() {
        // Arrange
        when(accountRepository.findByAccount("nobody")).thenReturn(Optional.empty());

        // Act
        Account result = facade.getByAccount("nobody");

        // Assert
        assertNull(result);
        verify(accountRepository).findByAccount("nobody");
    }

    @Test
    void shouldReturnAccountById() {
        // Arrange
        Account account = account();
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        // Act
        Account result = facade.getById(1L);

        // Assert
        assertSame(account, result);
        verify(accountRepository).findById(1L);
    }

    @Test
    void shouldThrowWhenAccountIdNotFound() {
        // Arrange
        when(accountRepository.findById(999L)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.getById(999L));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_NOT_FOUND.getCode(), ex.getCode());
        verify(accountRepository).findById(999L);
    }

    @Test
    void shouldDelegateCreateToRepository() {
        // Arrange
        Account account = account();
        when(accountRepository.save(account)).thenReturn(account);

        // Act
        Account result = facade.create(account);

        // Assert
        assertSame(account, result);
        verify(accountRepository).save(account);
    }

    @Test
    void shouldUpdateStatusWhenAccountExists() {
        // Arrange
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account()));

        // Act
        facade.updateStatus(1L, UserStatusEnum.DISABLED);

        // Assert
        verify(accountRepository).findById(1L);
        verify(accountRepository).updateStatus(1L, UserStatusEnum.DISABLED);
    }

    @Test
    void shouldNotUpdateStatusWhenAccountMissing() {
        // Arrange
        when(accountRepository.findById(1L)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.updateStatus(1L, UserStatusEnum.DISABLED));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_NOT_FOUND.getCode(), ex.getCode());
        verify(accountRepository).findById(1L);
        verify(accountRepository, never()).updateStatus(anyLong(), any());
    }

    @Test
    void shouldChangePasswordWhenOldPasswordMatches() {
        // Arrange
        Account account = account();
        PasswordAbility passwordAbility = mock(PasswordAbility.class);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(passwordAbility.matches("123456", "hash")).thenReturn(true);
        when(passwordAbility.encode("654321")).thenReturn("encoded-new");

        // Act
        facade.changePassword(1L, "123456", "654321", passwordAbility);

        // Assert
        assertEquals("encoded-new", account.getAccountInfo().getPassword().getHash());
        verify(passwordAbility).matches("123456", "hash");
        verify(passwordAbility).encode("654321");
        verify(accountRepository).updatePassword(1L, "encoded-new");
    }

    @Test
    void shouldThrowPasswordErrorWhenOldPasswordMismatch() {
        // Arrange
        Account account = account();
        PasswordAbility passwordAbility = mock(PasswordAbility.class);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(passwordAbility.matches("wrong", "hash")).thenReturn(false);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.changePassword(1L, "wrong", "654321", passwordAbility));

        // Assert
        assertEquals(UserServiceErrorCode.PASSWORD_ERROR.getCode(), ex.getCode());
        verify(passwordAbility, never()).encode(anyString());
        verify(accountRepository, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void shouldNotChangePasswordWhenAccountMissing() {
        // Arrange
        PasswordAbility passwordAbility = mock(PasswordAbility.class);
        when(accountRepository.findById(1L)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.changePassword(1L, "123456", "654321", passwordAbility));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(passwordAbility);
        verify(accountRepository, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void shouldDelegatePageToRepository() {
        // Arrange
        PageResult<Account> page = PageResult.of(List.of(account()), 1L, 1, 10);
        when(accountRepository.page(1, 10, "张", 1)).thenReturn(page);

        // Act
        PageResult<Account> result = facade.page(1, 10, "张", 1);

        // Assert
        assertSame(page, result);
        verify(accountRepository).page(1, 10, "张", 1);
    }
}
