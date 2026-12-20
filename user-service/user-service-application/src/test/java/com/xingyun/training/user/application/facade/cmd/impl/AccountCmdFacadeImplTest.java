package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.ability.TokenAbilityProvider;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.client.domain.request.account.CreateAccountRequest;
import com.xingyun.training.user.client.domain.request.account.LoginRequest;
import com.xingyun.training.user.client.domain.response.account.LoginResponse;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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
        assertEquals("BUYER", response.getRole());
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
    void createShouldThrowAccountExistsWhenAccountAlreadyTaken() {
        // Arrange: setup + mock
        when(accountDomainFacade.getByAccount("ops01")).thenReturn(new Account());

        // Act: run
        BizException ex = assertThrows(BizException.class, () -> facade.create(createRequest()));

        // Assert: verify（结果断言 + 交互验证）
        assertEquals(UserServiceErrorCode.ACCOUNT_EXISTS.getCode(), ex.getCode());
        verify(accountDomainFacade).getByAccount("ops01");
        verifyNoInteractions(passwordAbilityProvider);
    }

    @Test
    void createShouldThrowPhoneExistsWhenPhoneAlreadyTaken() {
        // Arrange: setup + mock
        when(accountDomainFacade.getByAccount("ops01")).thenReturn(null);
        when(accountDomainFacade.getByPhone("13800000009")).thenReturn(new Account());

        // Act: run
        BizException ex = assertThrows(BizException.class, () -> facade.create(createRequest()));

        // Assert: verify（结果断言 + 交互验证）
        assertEquals(UserServiceErrorCode.PHONE_EXISTS.getCode(), ex.getCode());
        verify(accountDomainFacade).getByAccount("ops01");
        verify(accountDomainFacade).getByPhone("13800000009");
        verifyNoInteractions(passwordAbilityProvider);
    }

    private CreateAccountRequest createRequest() {
        CreateAccountRequest request = new CreateAccountRequest();
        request.setAccount("ops01");
        request.setPassword("123456");
        request.setName("王五");
        request.setPhone("13800000009");
        request.setRole("BUYER");
        return request;
    }
}
