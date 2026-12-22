package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.client.domain.request.buyer.RegisterBuyerRequest;
import com.xingyun.training.user.client.domain.request.buyer.UpdateBuyerRequest;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.enums.buyer.CooperationStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：BuyerCmdFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class BuyerCmdFacadeImplTest {

    private static final long BUYER_ID = 1L;
    private static final long ACCOUNT_ID = 10L;

    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final BuyerDomainFacade buyerDomainFacade = mock(BuyerDomainFacade.class);
    private final PasswordAbilityProvider passwordAbilityProvider = mock(PasswordAbilityProvider.class);
    private final PasswordAbility passwordAbility = mock(PasswordAbility.class);

    private final BuyerCmdFacadeImpl facade = new BuyerCmdFacadeImpl(
            accountDomainFacade, buyerDomainFacade, passwordAbilityProvider);

    /**
     * 构造测试用的买家聚合根。
     */
    private Buyer buyer() {
        Buyer buyer = new Buyer();
        buyer.setId(BUYER_ID);
        buyer.getAccountInfo().setAccountId(ACCOUNT_ID);
        buyer.getAccountInfo().setAccount("buyer01");
        buyer.getAccountInfo().setName("张三");
        buyer.getAccountInfo().setStatus(UserStatusEnum.ENABLED);
        buyer.getAccountInfo().setRole(UserTypeEnum.BUYER);
        buyer.getBuyerInfo().setBuyerId(BUYER_ID);
        buyer.getBuyerInfo().setName("张三");
        buyer.getBuyerInfo().setPhone("13800000001");
        buyer.getBuyerInfo().setStatus(UserStatusEnum.ENABLED);
        buyer.getBuyerInfo().setCooperationStatus(CooperationStatusEnum.IN_PROGRESS.getCode());
        return buyer;
    }

    @Test
    void shouldRegisterBuyerWithEncodedPasswordAndBuyerProfile() {
        // Arrange
        RegisterBuyerRequest request = new RegisterBuyerRequest();
        request.setAccount(" buyer01 ");
        request.setPassword("123456");
        request.setName("张三");
        request.setPhone("13800000001");
        when(accountDomainFacade.getByAccount(" buyer01 ")).thenReturn(null);
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(passwordAbility.encode("123456")).thenReturn("encoded-hash");
        when(accountDomainFacade.create(any(Account.class))).thenAnswer(invocation -> {
            Account account = invocation.getArgument(0);
            account.setId(ACCOUNT_ID);
            account.getAccountInfo().setAccountId(ACCOUNT_ID);
            return account;
        });
        when(buyerDomainFacade.create(any(Buyer.class))).thenAnswer(invocation -> {
            Buyer buyer = invocation.getArgument(0);
            buyer.setId(BUYER_ID);
            buyer.getBuyerInfo().setBuyerId(BUYER_ID);
            return buyer;
        });

        // Act
        BuyerResponse response = facade.register(request);

        // Assert
        verify(accountDomainFacade).getByAccount(" buyer01 ");
        verify(passwordAbility).encode("123456");
        ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);
        verify(accountDomainFacade).create(accountCaptor.capture());
        Account createdAccount = accountCaptor.getValue();
        assertEquals("buyer01", createdAccount.getAccountInfo().getAccount());
        assertEquals("encoded-hash", createdAccount.getAccountInfo().getPassword().getHash());
        assertEquals("张三", createdAccount.getAccountInfo().getName());
        assertEquals("13800000001", createdAccount.getAccountInfo().getPhone().getValue());
        assertEquals(UserStatusEnum.ENABLED, createdAccount.getAccountInfo().getStatus());
        assertEquals(UserTypeEnum.BUYER, createdAccount.getAccountInfo().getRole());

        ArgumentCaptor<Buyer> buyerCaptor = ArgumentCaptor.forClass(Buyer.class);
        verify(buyerDomainFacade).create(buyerCaptor.capture());
        Buyer createdBuyer = buyerCaptor.getValue();
        assertSame(createdAccount.getAccountInfo(), createdBuyer.getAccountInfo());
        assertEquals("张三", createdBuyer.getBuyerInfo().getName());
        assertEquals("13800000001", createdBuyer.getBuyerInfo().getPhone());
        assertEquals(UserStatusEnum.ENABLED, createdBuyer.getBuyerInfo().getStatus());
        assertEquals(CooperationStatusEnum.IN_PROGRESS.getCode(),
                createdBuyer.getBuyerInfo().getCooperationStatus());

        assertEquals(BUYER_ID, response.getBuyerId());
        assertEquals(ACCOUNT_ID, response.getAccountId());
        assertEquals("张三", response.getName());
        assertEquals("138****0001", response.getPhone());
        assertEquals(UserStatusEnum.ENABLED.getCode(), response.getStatus());
        assertEquals(CooperationStatusEnum.IN_PROGRESS.getCode(), response.getCooperationStatus());
    }

    @Test
    void shouldRejectRegisterWhenAccountAlreadyExists() {
        // Arrange
        RegisterBuyerRequest request = new RegisterBuyerRequest();
        request.setAccount("buyer01");
        request.setPassword("123456");
        request.setName("张三");
        request.setPhone("13800000001");
        when(accountDomainFacade.getByAccount("buyer01")).thenReturn(new Account());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.register(request));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_EXISTS.getCode(), ex.getCode());
        verify(accountDomainFacade).getByAccount("buyer01");
        verify(accountDomainFacade, never()).create(any(Account.class));
        verifyNoInteractions(buyerDomainFacade, passwordAbilityProvider);
    }

    @Test
    void shouldNotRegisterWhenPasswordAbilityIsMissing() {
        // Arrange
        RegisterBuyerRequest request = new RegisterBuyerRequest();
        request.setAccount("buyer01");
        request.setPassword("123456");
        request.setName("张三");
        request.setPhone("13800000001");
        when(accountDomainFacade.getByAccount("buyer01")).thenReturn(null);
        when(passwordAbilityProvider.getDefault())
                .thenThrow(new BizException(UserServiceErrorCode.PASSWORD_ABILITY_NOT_FOUND));

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.register(request));

        // Assert
        assertEquals(UserServiceErrorCode.PASSWORD_ABILITY_NOT_FOUND.getCode(), ex.getCode());
        verify(accountDomainFacade).getByAccount("buyer01");
        verify(accountDomainFacade, never()).create(any(Account.class));
        verifyNoInteractions(buyerDomainFacade);
    }

    @Test
    void shouldUpdateProfileThroughConsumerAndReturnRefreshedBuyer() {
        // Arrange
        Buyer buyer = buyer();
        UpdateBuyerRequest request = new UpdateBuyerRequest();
        request.setName("李四");
        request.setPhone("13900000002");
        request.setCooperationStatus(CooperationStatusEnum.TERMINATED.getCode());
        when(buyerDomainFacade.getById(BUYER_ID)).thenReturn(buyer);
        doAnswer(invocation -> {
            Consumer<Buyer> consumer = invocation.getArgument(1);
            consumer.accept(buyer);
            return null;
        }).when(buyerDomainFacade).update(eq(BUYER_ID), any());

        // Act
        BuyerResponse response = facade.update(BUYER_ID, request);

        // Assert
        assertEquals("李四", buyer.getBuyerInfo().getName());
        assertEquals("13900000002", buyer.getBuyerInfo().getPhone());
        assertEquals(CooperationStatusEnum.TERMINATED.getCode(),
                buyer.getBuyerInfo().getCooperationStatus());
        assertEquals(UserStatusEnum.ENABLED, buyer.getBuyerInfo().getStatus());
        assertEquals("李四", response.getName());
        assertEquals("139****0002", response.getPhone());
        assertEquals(CooperationStatusEnum.TERMINATED.getCode(), response.getCooperationStatus());
        verify(buyerDomainFacade).update(eq(BUYER_ID), any());
        verify(buyerDomainFacade).getById(BUYER_ID);
    }

    @Test
    void shouldIgnoreBlankFieldsWhenUpdatingProfile() {
        // Arrange
        Buyer buyer = buyer();
        UpdateBuyerRequest request = new UpdateBuyerRequest();
        request.setName("   ");
        request.setPhone("");
        when(buyerDomainFacade.getById(BUYER_ID)).thenReturn(buyer);
        doAnswer(invocation -> {
            Consumer<Buyer> consumer = invocation.getArgument(1);
            consumer.accept(buyer);
            return null;
        }).when(buyerDomainFacade).update(eq(BUYER_ID), any());

        // Act
        facade.update(BUYER_ID, request);

        // Assert
        assertEquals("张三", buyer.getBuyerInfo().getName());
        assertEquals("13800000001", buyer.getBuyerInfo().getPhone());
        assertEquals(CooperationStatusEnum.IN_PROGRESS.getCode(),
                buyer.getBuyerInfo().getCooperationStatus());
        verify(buyerDomainFacade).update(eq(BUYER_ID), any());
        verify(buyerDomainFacade).getById(BUYER_ID);
    }

    @Test
    void shouldRejectInvalidCooperationStatusAndSkipReload() {
        // Arrange
        Buyer buyer = buyer();
        UpdateBuyerRequest request = new UpdateBuyerRequest();
        request.setCooperationStatus(99);
        doAnswer(invocation -> {
            Consumer<Buyer> consumer = invocation.getArgument(1);
            consumer.accept(buyer);
            return null;
        }).when(buyerDomainFacade).update(eq(BUYER_ID), any());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.update(BUYER_ID, request));

        // Assert
        assertEquals(UserServiceErrorCode.COOPERATION_STATUS_INVALID.getCode(), ex.getCode());
        verify(buyerDomainFacade).update(eq(BUYER_ID), any());
        verify(buyerDomainFacade, never()).getById(anyLong());
    }

    @Test
    void shouldUpdateStatusWhenStatusIsValid() {
        // Arrange
        Long buyerId = BUYER_ID;

        // Act
        facade.updateStatus(buyerId, UserStatusEnum.DISABLED.getCode());

        // Assert
        verify(buyerDomainFacade).updateStatus(buyerId, UserStatusEnum.DISABLED);
        verifyNoInteractions(accountDomainFacade, passwordAbilityProvider);
    }

    @Test
    void shouldThrowWhenStatusIsNull() {
        // Arrange
        Long buyerId = BUYER_ID;

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.updateStatus(buyerId, null));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(buyerDomainFacade, accountDomainFacade, passwordAbilityProvider);
    }

    @Test
    void shouldThrowWhenStatusIsUnknown() {
        // Arrange
        Long buyerId = BUYER_ID;

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.updateStatus(buyerId, 9));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(buyerDomainFacade, accountDomainFacade, passwordAbilityProvider);
    }
}
