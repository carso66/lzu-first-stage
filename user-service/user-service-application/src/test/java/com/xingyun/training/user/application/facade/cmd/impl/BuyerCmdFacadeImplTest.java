package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.client.domain.request.buyer.RegisterBuyerRequest;
import com.xingyun.training.user.client.domain.request.buyer.UpdateBuyerRequest;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.buyer.CooperationStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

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
 * <p> @description 单元测试：BuyerCmdFacadeImplTest（买家注册唯一性前置校验）。
 *
 * @author : 训练项目组
 * @date : 2026-12-20
 **/
class BuyerCmdFacadeImplTest {

    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final BuyerDomainFacade buyerDomainFacade = mock(BuyerDomainFacade.class);
    private final PasswordAbilityProvider passwordAbilityProvider = mock(PasswordAbilityProvider.class);

    private final BuyerCmdFacadeImpl facade = new BuyerCmdFacadeImpl(
            accountDomainFacade, buyerDomainFacade, passwordAbilityProvider);

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    void shouldThrowAccountExistsWhenAccountAlreadyTaken() {
        // Arrange
        when(accountDomainFacade.getByAccount("buyer01")).thenReturn(new Account());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.register(registerRequest()));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_EXISTS.getCode(), ex.getCode());
        verify(accountDomainFacade).getByAccount("buyer01");
        verifyNoInteractions(buyerDomainFacade, passwordAbilityProvider);
    }

    @Test
    void shouldThrowPhoneExistsWhenPhoneAlreadyTaken() {
        // Arrange
        when(accountDomainFacade.getByAccount("buyer01")).thenReturn(null);
        when(accountDomainFacade.getByPhone("13800000001")).thenReturn(new Account());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.register(registerRequest()));

        // Assert
        assertEquals(UserServiceErrorCode.PHONE_EXISTS.getCode(), ex.getCode());
        verify(accountDomainFacade).getByAccount("buyer01");
        verify(accountDomainFacade).getByPhone("13800000001");
        verifyNoInteractions(buyerDomainFacade, passwordAbilityProvider);
    }

    private Buyer buyer() {
        Buyer buyer = new Buyer();
        buyer.setId(1L);
        buyer.getAccountInfo().setAccountId(2L);
        buyer.getBuyerInfo().setName("张三");
        buyer.getBuyerInfo().setPhone("13800000001");
        buyer.getBuyerInfo().setStatus(UserStatusEnum.ENABLED);
        buyer.getBuyerInfo().setCooperationStatus(CooperationStatusEnum.IN_PROGRESS.getCode());
        return buyer;
    }

    @Test
    void shouldUpdateProfile() {
        // Arrange
        UserContextHolder.set(new UserContext(2L, 2L, "BUYER", "张三"));
        Buyer buyer = buyer();
        when(accountDomainFacade.getByPhone("13800000011")).thenReturn(null);
        doAnswer(invocation -> {
            Consumer<Buyer> consumer = invocation.getArgument(1);
            consumer.accept(buyer);
            return null;
        }).when(buyerDomainFacade).update(eq(1L), any());
        when(buyerDomainFacade.getById(1L)).thenReturn(buyer);

        UpdateBuyerRequest request = new UpdateBuyerRequest();
        request.setName("张三（新）");
        request.setPhone("13800000011");
        request.setCooperationStatus(CooperationStatusEnum.TERMINATED.getCode());

        // Act
        BuyerResponse response = facade.update(1L, request);

        // Assert
        assertEquals("张三（新）", response.getName());
        assertEquals("138****0011", response.getPhone());
        assertEquals(CooperationStatusEnum.TERMINATED.getCode(), response.getCooperationStatus());
        verify(accountDomainFacade).getByPhone("13800000011");
        verify(accountDomainFacade).updatePhone(2L, Phone.of("13800000011"));
        verify(buyerDomainFacade).update(eq(1L), any());
        verify(buyerDomainFacade, times(2)).getById(1L);
    }

    @Test
    void updateShouldThrowPhoneExistsWhenPhoneAlreadyTaken() {
        // Arrange
        UserContextHolder.set(new UserContext(2L, 2L, "BUYER", "张三"));
        when(buyerDomainFacade.getById(1L)).thenReturn(buyer());

        Account other = new Account();
        other.getAccountInfo().setAccountId(999L);
        when(accountDomainFacade.getByPhone("13800000099")).thenReturn(other);

        UpdateBuyerRequest request = new UpdateBuyerRequest();
        request.setName("张三");
        request.setPhone("13800000099");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.update(1L, request));

        // Assert
        assertEquals(UserServiceErrorCode.PHONE_EXISTS.getCode(), ex.getCode());
        verify(accountDomainFacade).getByPhone("13800000099");
        verify(buyerDomainFacade, never()).update(any(), any());
        verify(accountDomainFacade, never()).updatePhone(any(), any());
    }

    @Test
    void updateShouldNotSyncAccountWhenPhoneAbsent() {
        // Arrange
        UserContextHolder.set(new UserContext(2L, 2L, "BUYER", "张三"));
        Buyer buyer = buyer();
        doAnswer(invocation -> {
            Consumer<Buyer> consumer = invocation.getArgument(1);
            consumer.accept(buyer);
            return null;
        }).when(buyerDomainFacade).update(eq(1L), any());
        when(buyerDomainFacade.getById(1L)).thenReturn(buyer);

        UpdateBuyerRequest request = new UpdateBuyerRequest();
        request.setName("张三（新）");
        request.setCooperationStatus(CooperationStatusEnum.TERMINATED.getCode());

        // Act
        BuyerResponse response = facade.update(1L, request);

        // Assert
        assertEquals("张三（新）", response.getName());
        verify(accountDomainFacade, never()).getByPhone(any());
        verify(accountDomainFacade, never()).updatePhone(any(), any());
        verify(buyerDomainFacade).update(eq(1L), any());
    }

    @Test
    void updateShouldRejectWhenNotLoggedIn() {
        // Arrange
        UserContextHolder.clear();
        UpdateBuyerRequest request = new UpdateBuyerRequest();
        request.setName("张三");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.update(1L, request));

        // Assert
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(buyerDomainFacade);
    }

    @Test
    void updateShouldRejectWhenOperatingOthersBuyer() {
        // Arrange
        UserContextHolder.set(new UserContext(99L, 99L, "BUYER", "他人"));
        when(buyerDomainFacade.getById(1L)).thenReturn(buyer());
        UpdateBuyerRequest request = new UpdateBuyerRequest();
        request.setName("张三");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.update(1L, request));

        // Assert
        assertEquals(UserServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(buyerDomainFacade).getById(1L);
        verify(buyerDomainFacade, never()).update(any(), any());
    }

    @Test
    void shouldUpdateStatus() {
        // Arrange
        UserContextHolder.set(new UserContext(2L, 2L, "BUYER", "张三"));
        when(buyerDomainFacade.getById(1L)).thenReturn(buyer());

        // Act
        facade.updateStatus(1L, UserStatusEnum.DISABLED.getCode());

        // Assert
        verify(buyerDomainFacade).updateStatus(1L, UserStatusEnum.DISABLED);
    }

    @Test
    void updateStatusShouldRejectWhenNotLoggedIn() {
        // Arrange
        UserContextHolder.clear();

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.updateStatus(1L, UserStatusEnum.ENABLED.getCode()));

        // Assert
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(buyerDomainFacade);
    }

    @Test
    void updateStatusShouldRejectWhenOperatingOthersBuyer() {
        // Arrange
        UserContextHolder.set(new UserContext(99L, 99L, "BUYER", "他人"));
        when(buyerDomainFacade.getById(1L)).thenReturn(buyer());

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.updateStatus(1L, UserStatusEnum.ENABLED.getCode()));

        // Assert
        assertEquals(UserServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(buyerDomainFacade).getById(1L);
        verify(buyerDomainFacade, never()).updateStatus(any(), any());
    }

    @Test
    void shouldThrowInvalidStatusWhenStatusUnknown() {
        // Arrange
        UserContextHolder.set(new UserContext(2L, 2L, "BUYER", "张三"));
        when(buyerDomainFacade.getById(1L)).thenReturn(buyer());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.updateStatus(1L, 99));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
        verify(buyerDomainFacade).getById(1L);
        verify(buyerDomainFacade, never()).updateStatus(any(), any());
    }

    private RegisterBuyerRequest registerRequest() {
        RegisterBuyerRequest request = new RegisterBuyerRequest();
        request.setAccount("buyer01");
        request.setPassword("123456");
        request.setName("张三");
        request.setPhone("13800000001");
        return request;
    }
}
