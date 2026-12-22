package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.ability.TokenAbilityProvider;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.client.domain.request.account.ChangePasswordRequest;
import com.xingyun.training.user.client.domain.request.account.CreateAccountRequest;
import com.xingyun.training.user.client.domain.request.account.LoginRequest;
import com.xingyun.training.user.client.domain.request.account.SmsCodeRequest;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.client.domain.response.account.LoginResponse;
import com.xingyun.training.user.client.domain.response.account.SmsCodeResponse;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import com.xingyun.training.user.domain.ability.sms.SmsAbility;
import com.xingyun.training.user.domain.ability.token.TokenAbility;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Password;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：AccountCmdFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class AccountCmdFacadeImplTest {

    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final PasswordAbility passwordAbility = mock(PasswordAbility.class);
    private final TokenAbility tokenAbility = mock(TokenAbility.class);
    private final PasswordAbilityProvider passwordAbilityProvider = mock(PasswordAbilityProvider.class);
    private final TokenAbilityProvider tokenAbilityProvider = mock(TokenAbilityProvider.class);
    private final SmsAbility smsAbility = mock(SmsAbility.class);

    private final AccountCmdFacadeImpl facade = new AccountCmdFacadeImpl(
            accountDomainFacade, passwordAbilityProvider, tokenAbilityProvider, smsAbility);

    /**
     * 构造一个启用状态的买家账号。
     */
    private Account account() {
        Account account = new Account();
        account.setId(1L);
        account.getAccountInfo().setAccount("buyer01");
        account.getAccountInfo().setName("张三");
        account.getAccountInfo().setPassword(Password.of("hash"));
        account.getAccountInfo().setStatus(UserStatusEnum.ENABLED);
        account.getAccountInfo().setRole(UserTypeEnum.BUYER);
        return account;
    }

    @Test
    void shouldReturnTokenWhenPasswordMatches() {
        // Arrange: setup + mock
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(tokenAbilityProvider.getDefault()).thenReturn(tokenAbility);
        when(accountDomainFacade.getByAccount("buyer01")).thenReturn(account());
        when(passwordAbility.matches("123456", "hash")).thenReturn(true);
        when(tokenAbility.issue(any(UserContext.class))).thenReturn("token");
        LoginRequest request = new LoginRequest();
        request.setAccount("buyer01");
        request.setPassword("123456");

        // Act: run
        LoginResponse response = facade.login(request);

        // Assert: verify（结果断言 + 交互验证）
        assertEquals("token", response.getToken());
        assertEquals(1L, response.getAccountId());
        assertEquals(1L, response.getUserId());
        assertEquals("BUYER", response.getRole());
        assertEquals("张三", response.getName());
        verify(accountDomainFacade).getByAccount("buyer01");
        verify(passwordAbility).matches("123456", "hash");
        verify(tokenAbility).issue(any(UserContext.class));
    }

    @Test
    void shouldThrowWhenPasswordDoesNotMatch() {
        // Arrange: setup + mock
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(accountDomainFacade.getByAccount("buyer01")).thenReturn(account());
        when(passwordAbility.matches("bad", "hash")).thenReturn(false);
        LoginRequest request = new LoginRequest();
        request.setAccount("buyer01");
        request.setPassword("bad");

        // Act: run
        BizException ex = assertThrows(BizException.class, () -> facade.login(request));

        // Assert: verify（结果断言 + 交互验证）
        assertEquals(UserServiceErrorCode.LOGIN_FAILED.getCode(), ex.getCode());
        verify(accountDomainFacade).getByAccount("buyer01");
        verify(passwordAbility).matches("bad", "hash");
        verifyNoInteractions(tokenAbility);
    }

    @Test
    void shouldThrowWhenAccountNotFound() {
        // Arrange: setup + mock
        when(accountDomainFacade.getByAccount("nobody")).thenReturn(null);
        LoginRequest request = new LoginRequest();
        request.setAccount("nobody");
        request.setPassword("123456");

        // Act: run
        BizException ex = assertThrows(BizException.class, () -> facade.login(request));

        // Assert: verify（结果断言 + 交互验证）
        assertEquals(UserServiceErrorCode.LOGIN_FAILED.getCode(), ex.getCode());
        verify(accountDomainFacade).getByAccount("nobody");
        verifyNoInteractions(passwordAbility, tokenAbility);
    }

    @Test
    void shouldChangePasswordWithDefaultPasswordAbility() {
        // Arrange: setup + mock
        Long accountId = 1L;
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("123456");
        request.setNewPassword("654321");
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);

        // Act: run
        facade.changePassword(accountId, request);

        // Assert: verify（结果断言 + 交互验证）
        verify(passwordAbilityProvider).getDefault();
        verify(accountDomainFacade).changePassword(accountId, "123456", "654321", passwordAbility);
        verifyNoInteractions(tokenAbilityProvider, smsAbility);
    }

    @Test
    void shouldNotCallDomainFacadeWhenPasswordAbilityIsMissing() {
        // Arrange: setup + mock
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("123456");
        request.setNewPassword("654321");
        when(passwordAbilityProvider.getDefault())
                .thenThrow(new BizException(UserServiceErrorCode.PASSWORD_ABILITY_NOT_FOUND));

        // Act: run
        BizException ex = assertThrows(BizException.class, () -> facade.changePassword(1L, request));

        // Assert: verify（结果断言 + 交互验证）
        assertEquals(UserServiceErrorCode.PASSWORD_ABILITY_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(accountDomainFacade);
    }

    @Test
    void shouldUpdateStatusWhenStatusIsValid() {
        // Arrange: setup
        Long accountId = 1L;

        // Act: run
        facade.updateStatus(accountId, UserStatusEnum.DISABLED.getCode());

        // Assert: verify（结果断言 + 交互验证）
        verify(accountDomainFacade).updateStatus(accountId, UserStatusEnum.DISABLED);
        verifyNoInteractions(passwordAbilityProvider, tokenAbilityProvider, smsAbility);
    }

    @Test
    void shouldThrowWhenStatusIsNull() {
        // Arrange: setup
        Long accountId = 1L;

        // Act: run
        BizException ex = assertThrows(BizException.class, () -> facade.updateStatus(accountId, null));

        // Assert: verify（结果断言 + 交互验证）
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(accountDomainFacade);
    }

    @Test
    void shouldThrowWhenStatusIsUnknown() {
        // Arrange: setup
        Long accountId = 1L;

        // Act: run
        BizException ex = assertThrows(BizException.class, () -> facade.updateStatus(accountId, 9));

        // Assert: verify（结果断言 + 交互验证）
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(accountDomainFacade);
    }

    @Test
    void shouldCreateAccountWithEncodedPasswordAndDefaultFields() {
        // Arrange: setup + mock
        CreateAccountRequest request = new CreateAccountRequest();
        request.setAccount(" seller01 ");
        request.setPassword("123456");
        request.setName("李四");
        request.setPhone("13900000002");
        request.setRole("SELLER");
        when(accountDomainFacade.getByAccount(" seller01 ")).thenReturn(null);
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(passwordAbility.encode("123456")).thenReturn("encoded-hash");
        when(accountDomainFacade.create(any(Account.class))).thenAnswer(invocation -> {
            Account account = invocation.getArgument(0);
            account.setId(2L);
            account.getAccountInfo().setAccountId(2L);
            return account;
        });

        // Act: run
        AccountResponse response = facade.create(request);

        // Assert: verify（结果断言 + 交互验证）
        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountDomainFacade).getByAccount(" seller01 ");
        verify(passwordAbility).encode("123456");
        verify(accountDomainFacade).create(captor.capture());
        Account created = captor.getValue();
        assertEquals("seller01", created.getAccountInfo().getAccount());
        assertEquals("encoded-hash", created.getAccountInfo().getPassword().getHash());
        assertEquals("李四", created.getAccountInfo().getName());
        assertEquals("13900000002", created.getAccountInfo().getPhone().getValue());
        assertEquals(UserStatusEnum.ENABLED, created.getAccountInfo().getStatus());
        assertEquals(UserTypeEnum.SELLER, created.getAccountInfo().getRole());

        assertEquals(2L, response.getAccountId());
        assertEquals("seller01", response.getAccount());
        assertEquals("李四", response.getName());
        assertEquals("139****0002", response.getPhone());
        assertEquals(UserStatusEnum.ENABLED.getCode(), response.getStatus());
        assertEquals("SELLER", response.getRole());
        verifyNoInteractions(tokenAbilityProvider, smsAbility);
    }

    @Test
    void shouldRejectCreateWhenAccountAlreadyExists() {
        // Arrange: setup + mock
        CreateAccountRequest request = new CreateAccountRequest();
        request.setAccount("buyer01");
        request.setPassword("123456");
        request.setName("张三");
        request.setPhone("13800000001");
        request.setRole("BUYER");
        when(accountDomainFacade.getByAccount("buyer01")).thenReturn(account());

        // Act: run
        BizException ex = assertThrows(BizException.class, () -> facade.create(request));

        // Assert: verify（结果断言 + 交互验证）
        assertEquals(UserServiceErrorCode.ACCOUNT_EXISTS.getCode(), ex.getCode());
        verify(accountDomainFacade).getByAccount("buyer01");
        verify(accountDomainFacade, never()).create(any(Account.class));
        verifyNoInteractions(passwordAbilityProvider);
    }

    @Test
    void shouldSendSmsCodeThroughAbility() {
        // Arrange: setup + mock
        SmsCodeRequest request = new SmsCodeRequest();
        request.setPhone("13800000001");
        when(smsAbility.sendCode("13800000001")).thenReturn("654321");

        // Act: run
        SmsCodeResponse response = facade.sendSmsCode(request);

        // Assert: verify（结果断言 + 交互验证）
        assertEquals("654321", response.getCode());
        verify(smsAbility).sendCode("13800000001");
        verifyNoInteractions(accountDomainFacade, passwordAbilityProvider, tokenAbilityProvider);
    }

    @Test
    void shouldRejectDisabledAccountLoginWithoutIssuingToken() {
        // Arrange: setup + mock
        Account disabled = account();
        disabled.getAccountInfo().setStatus(UserStatusEnum.DISABLED);
        when(accountDomainFacade.getByAccount("buyer01")).thenReturn(disabled);
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        LoginRequest request = new LoginRequest();
        request.setAccount("buyer01");
        request.setPassword("123456");

        // Act: run
        BizException ex = assertThrows(BizException.class, () -> facade.login(request));

        // Assert: verify（结果断言 + 交互验证）
        assertEquals(UserServiceErrorCode.ACCOUNT_DISABLED.getCode(), ex.getCode());
        verify(accountDomainFacade).getByAccount("buyer01");
        verifyNoInteractions(passwordAbility, tokenAbilityProvider, smsAbility);
    }

    @Test
    void shouldRejectBlankAccountBeforeQuerying() {
        // Arrange: setup
        LoginRequest request = new LoginRequest();
        request.setAccount("   ");
        request.setPassword("123456");

        // Act: run
        BizException ex = assertThrows(BizException.class, () -> facade.login(request));

        // Assert: verify（结果断言 + 交互验证）
        assertEquals(UserServiceErrorCode.ACCOUNT_EMPTY.getCode(), ex.getCode());
        verifyNoInteractions(accountDomainFacade, passwordAbilityProvider, tokenAbilityProvider, smsAbility);
    }
}
