package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.client.domain.request.seller.UpdateSellerRequest;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：SellerCmdFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class SellerCmdFacadeImplTest {

    private static final long SELLER_ID = 1L;
    private static final long ACCOUNT_ID = 2L;

    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final SellerDomainFacade sellerDomainFacade = mock(SellerDomainFacade.class);
    private final PasswordAbilityProvider passwordAbilityProvider = mock(PasswordAbilityProvider.class);
    private final PasswordAbility passwordAbility = mock(PasswordAbility.class);

    private final SellerCmdFacadeImpl facade = new SellerCmdFacadeImpl(
            accountDomainFacade, sellerDomainFacade, passwordAbilityProvider);

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    void shouldRegisterSeller() {
        // Arrange
        RegisterSellerRequest request = registerRequest();
        when(accountDomainFacade.getByAccount("seller01")).thenReturn(null);
        when(accountDomainFacade.getByPhone("13800000002")).thenReturn(null);
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(passwordAbility.encode("123456")).thenReturn("hash");

        Account savedAccount = new Account();
        savedAccount.setId(ACCOUNT_ID);
        savedAccount.getAccountInfo().setAccountId(ACCOUNT_ID);
        savedAccount.getAccountInfo().setAccount("seller01");
        when(accountDomainFacade.create(any(Account.class))).thenReturn(savedAccount);

        Seller savedSeller = new Seller();
        savedSeller.setId(SELLER_ID);
        savedSeller.getAccountInfo().setAccountId(ACCOUNT_ID);
        savedSeller.getSellerInfo().setName("李四");
        savedSeller.getSellerInfo().setPhone("13800000002");
        savedSeller.getSellerInfo().setShopName("兰州优选旗舰店");
        savedSeller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        when(sellerDomainFacade.create(any(Seller.class))).thenReturn(savedSeller);

        // Act
        SellerResponse response = facade.register(request);

        // Assert
        assertEquals(SELLER_ID, response.getSellerId());
        assertEquals(ACCOUNT_ID, response.getAccountId());
        assertEquals("李四", response.getName());
        assertEquals("138****0002", response.getPhone());
        assertEquals("兰州优选旗舰店", response.getShopName());
        assertEquals(UserStatusEnum.ENABLED.getCode(), response.getStatus());

        ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);
        verify(accountDomainFacade).create(accountCaptor.capture());
        assertEquals("seller01", accountCaptor.getValue().getAccountInfo().getAccount());
        assertEquals(UserTypeEnum.SELLER, accountCaptor.getValue().getAccountInfo().getRole());
        assertEquals(UserStatusEnum.ENABLED, accountCaptor.getValue().getAccountInfo().getStatus());
        assertEquals("hash", accountCaptor.getValue().getAccountInfo().getPassword().getHash());

        ArgumentCaptor<Seller> sellerCaptor = ArgumentCaptor.forClass(Seller.class);
        verify(sellerDomainFacade).create(sellerCaptor.capture());
        assertEquals("李四", sellerCaptor.getValue().getSellerInfo().getName());
        assertEquals("13800000002", sellerCaptor.getValue().getSellerInfo().getPhone());
        assertEquals("兰州优选旗舰店", sellerCaptor.getValue().getSellerInfo().getShopName());
        assertEquals(UserStatusEnum.ENABLED, sellerCaptor.getValue().getSellerInfo().getStatus());
        assertEquals(ACCOUNT_ID, sellerCaptor.getValue().getAccountInfo().getAccountId());
    }

    @Test
    void shouldThrowAccountExistsWhenAccountAlreadyTaken() {
        // Arrange
        when(accountDomainFacade.getByAccount("seller01")).thenReturn(new Account());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.register(registerRequest()));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_EXISTS.getCode(), ex.getCode());
        verify(accountDomainFacade).getByAccount("seller01");
        verifyNoInteractions(sellerDomainFacade, passwordAbilityProvider);
    }

    @Test
    void shouldThrowPhoneExistsWhenPhoneAlreadyTaken() {
        // Arrange
        when(accountDomainFacade.getByAccount("seller01")).thenReturn(null);
        when(accountDomainFacade.getByPhone("13800000002")).thenReturn(new Account());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.register(registerRequest()));

        // Assert
        assertEquals(UserServiceErrorCode.PHONE_EXISTS.getCode(), ex.getCode());
        verify(accountDomainFacade).getByAccount("seller01");
        verify(accountDomainFacade).getByPhone("13800000002");
        verifyNoInteractions(sellerDomainFacade, passwordAbilityProvider);
    }

    @Test
    void shouldUpdateProfile() {
        // Arrange
        UserContextHolder.set(new UserContext(ACCOUNT_ID, ACCOUNT_ID, "SELLER", "李四"));
        UpdateSellerRequest request = new UpdateSellerRequest();
        request.setName("李四（新）");
        request.setPhone("13800000022");
        request.setShopName("兰州精选旗舰店");

        Seller seller = new Seller();
        seller.setId(SELLER_ID);
        seller.getAccountInfo().setAccountId(ACCOUNT_ID);
        seller.getSellerInfo().setName("旧名");
        seller.getSellerInfo().setPhone("13800000002");
        seller.getSellerInfo().setShopName("旧店");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);

        when(accountDomainFacade.getByPhone("13800000022")).thenReturn(null);
        doAnswer(invocation -> {
            Consumer<Seller> consumer = invocation.getArgument(1);
            consumer.accept(seller);
            return null;
        }).when(sellerDomainFacade).update(eq(SELLER_ID), any());
        when(sellerDomainFacade.getById(SELLER_ID)).thenReturn(seller);

        // Act
        SellerResponse response = facade.update(SELLER_ID, request);

        // Assert
        assertEquals("李四（新）", response.getName());
        assertEquals("138****0022", response.getPhone());
        assertEquals("兰州精选旗舰店", response.getShopName());
        verify(accountDomainFacade).getByPhone("13800000022");
        verify(accountDomainFacade).updatePhone(ACCOUNT_ID, Phone.of("13800000022"));
        verify(sellerDomainFacade).update(eq(SELLER_ID), any());
        verify(sellerDomainFacade, times(2)).getById(SELLER_ID);
    }

    @Test
    void updateShouldThrowPhoneExistsWhenPhoneAlreadyTaken() {
        // Arrange
        UserContextHolder.set(new UserContext(ACCOUNT_ID, ACCOUNT_ID, "SELLER", "李四"));
        Seller seller = new Seller();
        seller.setId(SELLER_ID);
        seller.getAccountInfo().setAccountId(ACCOUNT_ID);
        when(sellerDomainFacade.getById(SELLER_ID)).thenReturn(seller);

        Account other = new Account();
        other.getAccountInfo().setAccountId(999L);
        when(accountDomainFacade.getByPhone("13800000099")).thenReturn(other);

        UpdateSellerRequest request = new UpdateSellerRequest();
        request.setName("李四");
        request.setPhone("13800000099");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.update(SELLER_ID, request));

        // Assert
        assertEquals(UserServiceErrorCode.PHONE_EXISTS.getCode(), ex.getCode());
        verify(accountDomainFacade).getByPhone("13800000099");
        verify(sellerDomainFacade, never()).update(any(), any());
        verify(accountDomainFacade, never()).updatePhone(any(), any());
    }

    @Test
    void updateShouldNotSyncAccountWhenPhoneAbsent() {
        // Arrange
        UserContextHolder.set(new UserContext(ACCOUNT_ID, ACCOUNT_ID, "SELLER", "李四"));
        UpdateSellerRequest request = new UpdateSellerRequest();
        request.setName("李四（新）");
        request.setShopName("兰州精选旗舰店");

        Seller seller = new Seller();
        seller.setId(SELLER_ID);
        seller.getAccountInfo().setAccountId(ACCOUNT_ID);
        seller.getSellerInfo().setName("旧名");
        seller.getSellerInfo().setPhone("13800000002");
        seller.getSellerInfo().setShopName("旧店");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);

        doAnswer(invocation -> {
            Consumer<Seller> consumer = invocation.getArgument(1);
            consumer.accept(seller);
            return null;
        }).when(sellerDomainFacade).update(eq(SELLER_ID), any());
        when(sellerDomainFacade.getById(SELLER_ID)).thenReturn(seller);

        // Act
        SellerResponse response = facade.update(SELLER_ID, request);

        // Assert
        assertEquals("李四（新）", response.getName());
        verify(accountDomainFacade, never()).getByPhone(any());
        verify(accountDomainFacade, never()).updatePhone(any(), any());
        verify(sellerDomainFacade).update(eq(SELLER_ID), any());
    }

    @Test
    void shouldUpdateStatus() {
        // Arrange
        UserContextHolder.set(new UserContext(ACCOUNT_ID, ACCOUNT_ID, "SELLER", "李四"));
        Seller seller = new Seller();
        seller.setId(SELLER_ID);
        seller.getAccountInfo().setAccountId(ACCOUNT_ID);
        when(sellerDomainFacade.getById(SELLER_ID)).thenReturn(seller);

        // Act
        facade.updateStatus(SELLER_ID, UserStatusEnum.ENABLED.getCode());

        // Assert
        verify(sellerDomainFacade).updateStatus(SELLER_ID, UserStatusEnum.ENABLED);
    }

    @Test
    void shouldThrowInvalidStatusWhenStatusUnknown() {
        // Arrange
        UserContextHolder.set(new UserContext(ACCOUNT_ID, ACCOUNT_ID, "SELLER", "李四"));
        Seller seller = new Seller();
        seller.setId(SELLER_ID);
        seller.getAccountInfo().setAccountId(ACCOUNT_ID);
        when(sellerDomainFacade.getById(SELLER_ID)).thenReturn(seller);

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.updateStatus(SELLER_ID, 99));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
        verify(sellerDomainFacade).getById(SELLER_ID);
        verify(sellerDomainFacade, never()).updateStatus(any(), any());
    }

    @Test
    void updateShouldRejectWhenNotLoggedIn() {
        // Arrange
        UpdateSellerRequest request = new UpdateSellerRequest();
        request.setName("李四");
        UserContextHolder.clear();

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.update(SELLER_ID, request));

        // Assert
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(sellerDomainFacade);
    }

    @Test
    void updateShouldRejectWhenOperatingOthersSeller() {
        // Arrange
        UserContextHolder.set(new UserContext(99L, 99L, "SELLER", "他人"));
        Seller seller = new Seller();
        seller.setId(SELLER_ID);
        seller.getAccountInfo().setAccountId(ACCOUNT_ID);
        when(sellerDomainFacade.getById(SELLER_ID)).thenReturn(seller);
        UpdateSellerRequest request = new UpdateSellerRequest();
        request.setName("李四");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.update(SELLER_ID, request));

        // Assert
        assertEquals(UserServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(sellerDomainFacade).getById(SELLER_ID);
        verify(sellerDomainFacade, never()).update(any(), any());
    }

    @Test
    void updateStatusShouldRejectWhenNotLoggedIn() {
        // Arrange
        UserContextHolder.clear();

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.updateStatus(SELLER_ID, UserStatusEnum.ENABLED.getCode()));

        // Assert
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(sellerDomainFacade);
    }

    @Test
    void updateStatusShouldRejectWhenOperatingOthersSeller() {
        // Arrange
        UserContextHolder.set(new UserContext(99L, 99L, "SELLER", "他人"));
        Seller seller = new Seller();
        seller.setId(SELLER_ID);
        seller.getAccountInfo().setAccountId(ACCOUNT_ID);
        when(sellerDomainFacade.getById(SELLER_ID)).thenReturn(seller);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.updateStatus(SELLER_ID, UserStatusEnum.ENABLED.getCode()));

        // Assert
        assertEquals(UserServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(sellerDomainFacade).getById(SELLER_ID);
        verify(sellerDomainFacade, never()).updateStatus(any(), any());
    }

    private RegisterSellerRequest registerRequest() {
        RegisterSellerRequest request = new RegisterSellerRequest();
        request.setAccount("seller01");
        request.setPassword("123456");
        request.setName("李四");
        request.setPhone("13800000002");
        request.setShopName("兰州优选旗舰店");
        return request;
    }
}
