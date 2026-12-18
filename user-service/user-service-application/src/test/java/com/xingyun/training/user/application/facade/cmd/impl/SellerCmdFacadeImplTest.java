package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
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
import com.xingyun.training.user.domain.aggregate.account.valueobject.Password;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * SellerCmdFacadeImplTest
 * @author renyuhang
 * @date 2026-12-07
 */
class SellerCmdFacadeImplTest {

    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final SellerDomainFacade sellerDomainFacade = mock(SellerDomainFacade.class);
    private final PasswordAbilityProvider passwordAbilityProvider = mock(PasswordAbilityProvider.class);
    private final PasswordAbility passwordAbility = mock(PasswordAbility.class);
    private final SellerCmdFacadeImpl facade = new SellerCmdFacadeImpl(
            accountDomainFacade, sellerDomainFacade, passwordAbilityProvider);

    @Test
    void shouldRegisterSellerAndCreateAccountBeforeSeller() {
        // Arrange
        RegisterSellerRequest request = registerRequest();
        Account savedAccount = account(10L, "seller01");
        Seller savedSeller = seller(20L, savedAccount);
        when(accountDomainFacade.getByAccount(" seller01 ")).thenReturn(null);
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(passwordAbility.encode("plain-password")).thenReturn("encoded-password");
        when(accountDomainFacade.create(any(Account.class))).thenReturn(savedAccount);
        when(sellerDomainFacade.create(any(Seller.class))).thenReturn(savedSeller);

        // Act
        SellerResponse response = facade.register(request);

        // Assert
        assertEquals(20L, response.getSellerId());
        assertEquals(10L, response.getAccountId());
        assertEquals("卖家姓名", response.getName());
        assertEquals("138****0001", response.getPhone());
        assertEquals("示例店铺", response.getShopName());

        ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);
        verify(accountDomainFacade).create(accountCaptor.capture());
        Account createdAccount = accountCaptor.getValue();
        assertEquals("seller01", createdAccount.getAccountInfo().getAccount());
        assertEquals("encoded-password", createdAccount.getAccountInfo().getPassword().getHash());
        assertEquals("卖家姓名", createdAccount.getAccountInfo().getName());
        assertEquals("13800000001", createdAccount.getAccountInfo().getPhone().getValue());
        assertEquals(UserStatusEnum.ENABLED, createdAccount.getAccountInfo().getStatus());
        assertEquals(UserTypeEnum.SELLER, createdAccount.getAccountInfo().getRole());

        ArgumentCaptor<Seller> sellerCaptor = ArgumentCaptor.forClass(Seller.class);
        verify(sellerDomainFacade).create(sellerCaptor.capture());
        Seller createdSeller = sellerCaptor.getValue();
        assertEquals(10L, createdSeller.getAccountInfo().getAccountId());
        assertEquals("卖家姓名", createdSeller.getSellerInfo().getName());
        assertEquals("13800000001", createdSeller.getSellerInfo().getPhone());
        assertEquals("示例店铺", createdSeller.getSellerInfo().getShopName());

        InOrder order = inOrder(accountDomainFacade, sellerDomainFacade);
        order.verify(accountDomainFacade).create(any(Account.class));
        order.verify(sellerDomainFacade).create(any(Seller.class));
    }

    @Test
    void shouldRejectRegistrationWhenAccountAlreadyExists() {
        // Arrange
        RegisterSellerRequest request = registerRequest();
        when(accountDomainFacade.getByAccount(" seller01 ")).thenReturn(account(10L, "seller01"));

        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.register(request));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_EXISTS.getCode(), exception.getCode());
        verify(accountDomainFacade, never()).create(any(Account.class));
        verifyNoInteractions(passwordAbilityProvider, passwordAbility, sellerDomainFacade);
    }

    @Test
    void shouldPropagateSellerCreationFailureAfterCreatingAccount() {
        // Arrange
        RegisterSellerRequest request = registerRequest();
        Account savedAccount = account(10L, "seller01");
        when(accountDomainFacade.getByAccount(" seller01 ")).thenReturn(null);
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(passwordAbility.encode("plain-password")).thenReturn("encoded-password");
        when(accountDomainFacade.create(any(Account.class))).thenReturn(savedAccount);
        when(sellerDomainFacade.create(any(Seller.class)))
                .thenThrow(new IllegalStateException("seller insert failed"));

        // Act
        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> facade.register(request));

        // Assert
        assertEquals("seller insert failed", exception.getMessage());
        verify(accountDomainFacade).create(any(Account.class));
        verify(sellerDomainFacade).create(any(Seller.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldUpdateSellerProfileAndReturnUpdatedSeller() {
        // Arrange
        Long sellerId = 20L;
        UpdateSellerRequest request = new UpdateSellerRequest();
        request.setName("新姓名");
        request.setShopName("新店铺");
        Seller updatedSeller = seller(sellerId, account(10L, "seller01"));
        updatedSeller.getSellerInfo().setName("新姓名");
        updatedSeller.getSellerInfo().setShopName("新店铺");
        updatedSeller.getSellerInfo().setPhone("13800000001");
        updatedSeller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        when(sellerDomainFacade.getById(sellerId)).thenReturn(updatedSeller);

        // Act
        SellerResponse response = facade.update(sellerId, request);

        // Assert
        assertEquals(sellerId, response.getSellerId());
        assertEquals("新姓名", response.getName());
        assertEquals("新店铺", response.getShopName());
        assertEquals("138****0001", response.getPhone());

        ArgumentCaptor<java.util.function.Consumer<Seller>> consumerCaptor =
                ArgumentCaptor.forClass(java.util.function.Consumer.class);
        verify(sellerDomainFacade).update(org.mockito.ArgumentMatchers.eq(sellerId), consumerCaptor.capture());
        Seller sellerToUpdate = seller(sellerId, account(10L, "seller01"));
        sellerToUpdate.getSellerInfo().setName("旧姓名");
        sellerToUpdate.getSellerInfo().setPhone("13800000001");
        sellerToUpdate.getSellerInfo().setShopName("旧店铺");
        consumerCaptor.getValue().accept(sellerToUpdate);
        assertEquals("新姓名", sellerToUpdate.getSellerInfo().getName());
        assertEquals("13800000001", sellerToUpdate.getSellerInfo().getPhone());
        assertEquals("新店铺", sellerToUpdate.getSellerInfo().getShopName());
        verify(sellerDomainFacade).getById(sellerId);
    }

    @Test
    void shouldUpdateSellerStatusWhenStatusCodeIsValid() {
        // Arrange
        Long sellerId = 20L;
        Integer enabledStatus = UserStatusEnum.ENABLED.getCode();

        // Act
        facade.updateStatus(sellerId, enabledStatus);

        // Assert
        verify(sellerDomainFacade).updateStatus(sellerId, UserStatusEnum.ENABLED);
    }

    @Test
    void shouldRejectNullSellerStatus() {
        // Arrange
        Long sellerId = 20L;

        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.updateStatus(sellerId, null));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), exception.getCode());
        verifyNoInteractions(sellerDomainFacade);
    }

    @Test
    void shouldRejectInvalidSellerStatus() {
        // Arrange
        Long sellerId = 20L;

        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.updateStatus(sellerId, -1));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), exception.getCode());
        verifyNoInteractions(sellerDomainFacade);
    }

    private RegisterSellerRequest registerRequest() {
        RegisterSellerRequest request = new RegisterSellerRequest();
        request.setAccount(" seller01 ");
        request.setPassword("plain-password");
        request.setName("卖家姓名");
        request.setPhone("13800000001");
        request.setShopName("示例店铺");
        return request;
    }

    private Account account(long accountId, String accountName) {
        Account account = new Account();
        account.setId(accountId);
        account.getAccountInfo().setAccountId(accountId);
        account.getAccountInfo().setAccount(accountName);
        account.getAccountInfo().setPassword(Password.of("stored-hash"));
        return account;
    }

    private Seller seller(long sellerId, Account account) {
        Seller seller = new Seller();
        seller.setId(sellerId);
        seller.getAccountInfo().setAccountId(account.getId());
        seller.getSellerInfo().setSellerId(sellerId);
        seller.getSellerInfo().setName("卖家姓名");
        seller.getSellerInfo().setPhone("13800000001");
        seller.getSellerInfo().setShopName("示例店铺");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        return seller;
    }
}
