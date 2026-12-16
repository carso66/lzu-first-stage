package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.ability.TokenAbilityProvider;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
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
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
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

    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final BuyerDomainFacade buyerDomainFacade = mock(BuyerDomainFacade.class);
    private final SellerDomainFacade sellerDomainFacade = mock(SellerDomainFacade.class);
    private final PasswordAbility passwordAbility = mock(PasswordAbility.class);
    private final TokenAbility tokenAbility = mock(TokenAbility.class);
    private final PasswordAbilityProvider passwordAbilityProvider = mock(PasswordAbilityProvider.class);
    private final TokenAbilityProvider tokenAbilityProvider = mock(TokenAbilityProvider.class);
    private final SmsAbility smsAbility = mock(SmsAbility.class);

    private final AccountCmdFacadeImpl facade = new AccountCmdFacadeImpl(
            accountDomainFacade, buyerDomainFacade, sellerDomainFacade,
            passwordAbilityProvider, tokenAbilityProvider, smsAbility);

    /**
     * 构造一个启用状态的买家账号。
     */
    private Account account() {
        return account(1L, UserTypeEnum.BUYER, "buyer01", "张三");
    }

    /**
     * 构造指定 id / 角色的启用账号。
     */
    private Account account(long id, UserTypeEnum role, String accountName, String name) {
        Account account = new Account();
        account.setId(id);
        account.getAccountInfo().setAccount(accountName);
        account.getAccountInfo().setName(name);
        account.getAccountInfo().setPassword(Password.of("hash"));
        account.getAccountInfo().setStatus(UserStatusEnum.ENABLED);
        account.getAccountInfo().setRole(role);
        return account;
    }

    /**
     * 构造买家 / 卖家身份对象，id 与账号 id 刻意不同以验证身份 id 不是 accountId。
     */
    private Buyer buyer(long id) {
        Buyer buyer = new Buyer();
        buyer.setId(id);
        return buyer;
    }

    private Seller seller(long id) {
        Seller seller = new Seller();
        seller.setId(id);
        return seller;
    }

    @Test
    void shouldReturnTokenWithBuyerIdentityWhenPasswordMatches() {
        // Arrange: setup + mock
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(tokenAbilityProvider.getDefault()).thenReturn(tokenAbility);
        when(accountDomainFacade.getByAccount("buyer01")).thenReturn(account());
        when(passwordAbility.matches("123456", "hash")).thenReturn(true);
        when(buyerDomainFacade.getByAccountId(1L)).thenReturn(buyer(11L));
        when(tokenAbility.issue(any(UserContext.class))).thenReturn("token");
        LoginRequest request = new LoginRequest();
        request.setAccount("buyer01");
        request.setPassword("123456");

        // Act: run
        LoginResponse response = facade.login(request);

        // Assert: verify（结果断言 + 交互验证）
        assertEquals("token", response.getToken());
        assertEquals(1L, response.getAccountId());
        assertEquals(11L, response.getIdentityId());
        assertEquals("BUYER", response.getRole());
        verify(accountDomainFacade).getByAccount("buyer01");
        verify(passwordAbility).matches("123456", "hash");
        ArgumentCaptor<UserContext> captor = ArgumentCaptor.forClass(UserContext.class);
        verify(tokenAbility).issue(captor.capture());
        assertEquals(1L, captor.getValue().getAccountId());
        assertEquals(11L, captor.getValue().getIdentityId());
        assertEquals(UserTypeEnum.BUYER, captor.getValue().getRole());
        verifyNoInteractions(sellerDomainFacade);
    }

    @Test
    void shouldReturnTokenWithSellerIdentityWhenPasswordMatches() {
        // Arrange: 卖家账号 id=2，卖家身份 id=20，二者不相等
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(tokenAbilityProvider.getDefault()).thenReturn(tokenAbility);
        when(accountDomainFacade.getByAccount("seller01"))
                .thenReturn(account(2L, UserTypeEnum.SELLER, "seller01", "李四"));
        when(passwordAbility.matches("123456", "hash")).thenReturn(true);
        when(sellerDomainFacade.getByAccountId(2L)).thenReturn(seller(20L));
        when(tokenAbility.issue(any(UserContext.class))).thenReturn("token");
        LoginRequest request = new LoginRequest();
        request.setAccount("seller01");
        request.setPassword("123456");

        // Act
        LoginResponse response = facade.login(request);

        // Assert
        assertEquals("token", response.getToken());
        assertEquals(2L, response.getAccountId());
        assertEquals(20L, response.getIdentityId());
        assertEquals("SELLER", response.getRole());
        ArgumentCaptor<UserContext> captor = ArgumentCaptor.forClass(UserContext.class);
        verify(tokenAbility).issue(captor.capture());
        assertEquals(2L, captor.getValue().getAccountId());
        assertEquals(20L, captor.getValue().getIdentityId());
        verifyNoInteractions(buyerDomainFacade);
    }

    @Test
    void shouldRejectLoginWhenIdentityMissing() {
        // Arrange: 账号存在但买家档案缺失
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(accountDomainFacade.getByAccount("buyer01")).thenReturn(account());
        when(passwordAbility.matches("123456", "hash")).thenReturn(true);
        when(buyerDomainFacade.getByAccountId(1L))
                .thenThrow(new BizException(UserServiceErrorCode.BUYER_NOT_FOUND));
        LoginRequest request = new LoginRequest();
        request.setAccount("buyer01");
        request.setPassword("123456");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.login(request));

        // Assert
        assertEquals(UserServiceErrorCode.BUYER_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(tokenAbility);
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
        verifyNoInteractions(tokenAbility, buyerDomainFacade, sellerDomainFacade);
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
        verifyNoInteractions(passwordAbility, tokenAbility, buyerDomainFacade, sellerDomainFacade);
    }
}
