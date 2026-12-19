package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Password;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import java.util.function.Consumer;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 改密要验证旧密码，成功后只保存新密码的 hash。 */
class AccountDomainFacadeImplTest {

    @Test
    void updateProfileDelegatesPartialChangeToRepository() {
        // Arrange
        Account account = new Account();
        account.getAccountInfo().setPassword(Password.of("unchanged-hash"));
        doAnswer(call -> {
            Consumer<Account> change = call.getArgument(1);
            change.accept(account);
            return null;
        }).when(repository).update(eq(1L), any());
        // Act
        facade.updateProfile(1L, "新姓名", "13900000001");
        // Assert
        verify(repository).update(eq(1L), any());
        assertEquals("新姓名", account.getAccountInfo().getName());
        assertEquals("13900000001", account.getAccountInfo().getPhone().getValue());
        assertEquals("unchanged-hash", account.getAccountInfo().getPassword().getHash());
    }
    private final AccountRepository repository = mock(AccountRepository.class);
    private final PasswordAbility ability = mock(PasswordAbility.class);
    private final AccountDomainFacadeImpl facade = new AccountDomainFacadeImpl(repository);

    private Account account() {
        Account account = new Account();
        account.setId(1L);
        account.getAccountInfo().setPassword(Password.of("old-hash"));
        when(repository.findById(1L)).thenReturn(Optional.of(account));
        return account;
    }

    @Test
    void changePasswordPersistsEncodedPassword() {
        Account account = account();
        when(ability.matches("old", "old-hash")).thenReturn(true);
        when(ability.encode("new")).thenReturn("new-hash");
        facade.changePassword(1L, "old", "new", ability);
        assertEquals("new-hash", account.getAccountInfo().getPassword().getHash());
        verify(repository).updatePassword(1L, "new-hash");
    }

    @Test
    void wrongOldPasswordDoesNotWrite() {
        account();
        BizException exception = assertThrows(BizException.class,
                () -> facade.changePassword(1L, "wrong", "new", ability));
        assertEquals(UserServiceErrorCode.PASSWORD_ERROR.getCode(), exception.getCode());
        verify(repository, never()).updatePassword(any(), any());
        verify(ability, never()).encode(any());
    }

    @Test
    void missingAccountIsRejectedBeforeChangingPassword() {
        when(repository.findById(1L)).thenReturn(Optional.empty());
        BizException exception = assertThrows(BizException.class,
                () -> facade.changePassword(1L, "old", "new", ability));
        assertEquals(UserServiceErrorCode.ACCOUNT_NOT_FOUND.getCode(), exception.getCode());
        verifyNoInteractions(ability);
        verify(repository, never()).updatePassword(any(), any());
    }

    @Test
    void updateStatusRequiresAnExistingAccount() {
        account();
        facade.updateStatus(1L, UserStatusEnum.DISABLED);
        verify(repository).updateStatus(1L, UserStatusEnum.DISABLED);
    }

    @Test
    void missingAccountCannotBeDisabled() {
        when(repository.findById(1L)).thenReturn(Optional.empty());
        BizException exception = assertThrows(BizException.class,
                () -> facade.updateStatus(1L, UserStatusEnum.DISABLED));
        assertEquals(UserServiceErrorCode.ACCOUNT_NOT_FOUND.getCode(), exception.getCode());
        verify(repository, never()).updateStatus(any(), any());
    }
}
