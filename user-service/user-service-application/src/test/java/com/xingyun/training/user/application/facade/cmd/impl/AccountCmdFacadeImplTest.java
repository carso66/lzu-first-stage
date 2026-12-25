package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.ability.TokenAbilityProvider;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.client.domain.request.account.LoginRequest;
import com.xingyun.training.user.client.domain.request.account.ChangePasswordRequest;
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
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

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

    @Test
    void changePasswordUsesConfiguredPasswordAbility() {
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("old");
        request.setNewPassword("new");
        facade.changePassword(1L, request);
        verify(accountDomainFacade).changePassword(1L, "old", "new", passwordAbility);
    }

    @Test
    void updateStatusConvertsCodeToEnum() {
        facade.updateStatus(1L, 0);
        verify(accountDomainFacade).updateStatus(1L, UserStatusEnum.DISABLED);
    }

    @Test
    void invalidAndNullStatusDoNotReachDomain() {
        for (Integer status : java.util.Arrays.asList(null, -1, 2)) {
            BizException exception = assertThrows(BizException.class,
                    () -> facade.updateStatus(1L, status));
            assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), exception.getCode());
        }
        verifyNoInteractions(accountDomainFacade);
    }

    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final PasswordAbility passwordAbility = mock(PasswordAbility.class);
    private final TokenAbility tokenAbility = mock(TokenAbility.class);
    private final PasswordAbilityProvider passwordAbilityProvider = mock(PasswordAbilityProvider.class);
    private final TokenAbilityProvider tokenAbilityProvider = mock(TokenAbilityProvider.class);
    private final SmsAbility smsAbility = mock(SmsAbility.class);
    private final SellerDomainFacade sellerDomainFacade = mock(SellerDomainFacade.class);
    private final BuyerDomainFacade buyerDomainFacade = mock(BuyerDomainFacade.class);

    private final AccountCmdFacadeImpl facade = new AccountCmdFacadeImpl(
            accountDomainFacade, passwordAbilityProvider, tokenAbilityProvider, smsAbility, sellerDomainFacade, buyerDomainFacade);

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
        Buyer buyer = new Buyer();
        buyer.setId(7L);
        when(buyerDomainFacade.getByAccountId(1L)).thenReturn(buyer);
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
        assertEquals(7L, response.getUserId());
        ArgumentCaptor<UserContext> captor = ArgumentCaptor.forClass(UserContext.class);
        verify(tokenAbility).issue(captor.capture());
        assertEquals(1L, captor.getValue().getAccountId());
        assertEquals(7L, captor.getValue().getUserId());
        assertEquals("BUYER", response.getRole());
        verifyNoInteractions(sellerDomainFacade);
        verify(accountDomainFacade).getByAccount("buyer01");
        verify(passwordAbility).matches("123456", "hash");

    }

    @Test
    void shouldUseSellerIdForTokenAndLoginResponse() {
        // 账号 10 关联卖家 3，避免两个自增主键相同时掩盖错误。
        LoginRequest request = sellerLoginRequest();
        Seller seller = new Seller();
        seller.setId(3L);
        when(sellerDomainFacade.getByAccountId(10L)).thenReturn(seller);
        when(tokenAbilityProvider.getDefault()).thenReturn(tokenAbility);
        when(tokenAbility.issue(any(UserContext.class))).thenReturn("token");

        LoginResponse response = facade.login(request);

        ArgumentCaptor<UserContext> captor = ArgumentCaptor.forClass(UserContext.class);
        verify(tokenAbility).issue(captor.capture());
        assertEquals(10L, captor.getValue().getAccountId());
        assertEquals(3L, captor.getValue().getUserId());
        assertEquals(10L, response.getAccountId());
        assertEquals(3L, response.getUserId());
        assertEquals("SELLER", response.getRole());
    }

    @Test
    void shouldNotIssueTokenWhenSellerProfileIsMissing() {
        LoginRequest request = sellerLoginRequest();
        when(sellerDomainFacade.getByAccountId(10L))
                .thenThrow(new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));

        BizException error = assertThrows(BizException.class, () -> facade.login(request));

        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), error.getCode());
        verifyNoInteractions(tokenAbilityProvider, tokenAbility);
    }

    private LoginRequest sellerLoginRequest() {
        Account sellerAccount = account();
        sellerAccount.setId(10L);
        sellerAccount.getAccountInfo().setAccount("seller10");
        sellerAccount.getAccountInfo().setRole(UserTypeEnum.SELLER);
        when(accountDomainFacade.getByAccount("seller10")).thenReturn(sellerAccount);
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(passwordAbility.matches("123456", "hash")).thenReturn(true);
        LoginRequest request = new LoginRequest();
        request.setAccount("seller10");
        request.setPassword("123456");
        return request;
    }

    @Test
    void shouldThrowWhenPasswordDoesNotMatch() {
        // Arrange: setup + mock
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(accountDomainFacade.getByAccount("buyer01")).thenReturn(account());
        Buyer buyer = new Buyer();
        buyer.setId(7L);
        when(buyerDomainFacade.getByAccountId(1L)).thenReturn(buyer);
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
    void accountWithoutBuyerProfileCanLoginButHasNoBuyerId() {
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(tokenAbilityProvider.getDefault()).thenReturn(tokenAbility);
        when(accountDomainFacade.getByAccount("buyer01")).thenReturn(account());
        when(passwordAbility.matches("123456", "hash")).thenReturn(true);
        when(buyerDomainFacade.getByAccountId(1L))
                .thenThrow(new BizException(UserServiceErrorCode.BUYER_NOT_FOUND));
        when(tokenAbility.issue(any(UserContext.class))).thenReturn("token");
        LoginRequest request = new LoginRequest();
        request.setAccount("buyer01");
        request.setPassword("123456");

        LoginResponse response = facade.login(request);

        assertEquals(1L, response.getAccountId());
        org.junit.jupiter.api.Assertions.assertNull(response.getUserId());
        ArgumentCaptor<UserContext> captor = ArgumentCaptor.forClass(UserContext.class);
        verify(tokenAbility).issue(captor.capture());
        org.junit.jupiter.api.Assertions.assertNull(captor.getValue().getUserId());
    }

    @Test
    void buyerLookupFailureDoesNotIssueToken() {
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(accountDomainFacade.getByAccount("buyer01")).thenReturn(account());
        when(passwordAbility.matches("123456", "hash")).thenReturn(true);
        when(buyerDomainFacade.getByAccountId(1L))
                .thenThrow(new BizException(UserServiceErrorCode.UNAUTHORIZED));
        LoginRequest request = new LoginRequest();
        request.setAccount("buyer01");
        request.setPassword("123456");

        BizException error = assertThrows(BizException.class, () -> facade.login(request));

        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), error.getCode());
        verifyNoInteractions(tokenAbility);
    }
}
