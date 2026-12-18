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
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.util.function.Consumer;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 写操作单测：注册角色/密码、账号冲突、局部修改和状态校验。 */
class SellerCmdFacadeImplTest {
    private final AccountDomainFacade accounts = mock(AccountDomainFacade.class);
    private final SellerDomainFacade sellers = mock(SellerDomainFacade.class);
    private final PasswordAbilityProvider provider = mock(PasswordAbilityProvider.class);
    private final PasswordAbility ability = mock(PasswordAbility.class);
    private final SellerCmdFacadeImpl facade = new SellerCmdFacadeImpl(accounts, sellers, provider);

    private RegisterSellerRequest request() {
        RegisterSellerRequest request = new RegisterSellerRequest();
        request.setAccount("seller01");
        request.setPassword("123456");
        request.setName("张三");
        request.setPhone("13800000001");
        request.setShopName("测试店铺");
        return request;
    }

    @Test
    void registerCreatesSellerAccountWithEncodedPassword() {
        // Arrange：用 mock 模拟数据库生成 ID。
        when(provider.getDefault()).thenReturn(ability);
        when(ability.encode("123456")).thenReturn("encoded-hash");
        when(accounts.create(any(Account.class))).thenAnswer(call -> {
            Account account = call.getArgument(0);
            account.setId(10L);
            account.getAccountInfo().setAccountId(10L);
            return account;
        });
        when(sellers.create(any(Seller.class))).thenAnswer(call -> {
            Seller seller = call.getArgument(0);
            seller.setId(20L);
            return seller;
        });
        // Act
        SellerResponse response = facade.register(request());
        // Assert：账号必须是卖家角色，保存的是 hash。
        ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);
        org.mockito.InOrder order = inOrder(accounts, sellers);
        order.verify(accounts).getByAccount("seller01");
        order.verify(accounts).create(accountCaptor.capture());
        ArgumentCaptor<Seller> sellerCaptor = ArgumentCaptor.forClass(Seller.class);
        order.verify(sellers).create(sellerCaptor.capture());
        Account account = accountCaptor.getValue();
        assertEquals(UserTypeEnum.SELLER, account.getAccountInfo().getRole());
        assertEquals(UserStatusEnum.ENABLED, account.getAccountInfo().getStatus());
        assertEquals("encoded-hash", account.getAccountInfo().getPassword().getHash());
        assertSame(account.getAccountInfo(), sellerCaptor.getValue().getAccountInfo());
        assertEquals(20L, response.getSellerId());
        assertEquals(10L, response.getAccountId());
        assertEquals("测试店铺", response.getShopName());
        assertEquals("138****0001", response.getPhone());
    }

    @Test
    void existingAccountPreventsRegistration() {
        when(accounts.getByAccount("seller01")).thenReturn(new Account());
        BizException exception = assertThrows(BizException.class, () -> facade.register(request()));
        assertEquals(UserServiceErrorCode.ACCOUNT_EXISTS.getCode(), exception.getCode());
        verify(accounts, never()).create(any());
        verifyNoInteractions(provider, sellers);
    }

    @Test
    void updateOnlyChangesProvidedProfileFieldsAndReturnsFreshResult() {
        Seller seller = new Seller();
        seller.setId(20L);
        seller.getAccountInfo().setAccountId(10L);
        seller.getSellerInfo().setName("原姓名");
        seller.getSellerInfo().setPhone("13800000001");
        seller.getSellerInfo().setShopName("原店铺");
        doAnswer(call -> {
            Consumer<Seller> change = call.getArgument(1);
            change.accept(seller);
            return null;
        }).when(sellers).update(eq(20L), any());
        when(sellers.getById(20L)).thenReturn(seller);
        UpdateSellerRequest request = new UpdateSellerRequest();
        request.setShopName("新店铺");
        SellerResponse response = facade.update(20L, request);
        assertEquals("新店铺", response.getShopName());
        assertEquals("原姓名", response.getName());
        assertEquals("138****0001", response.getPhone());
        verify(sellers, times(2)).getById(20L);
        verify(accounts).updateProfile(10L, null, null);
    }

    @Test
    void updateSynchronizesNameAndPhoneUsingAssociatedAccountId() {
        // Arrange
        Seller seller = new Seller();
        seller.setId(20L);
        seller.getAccountInfo().setAccountId(10L);
        when(sellers.getById(20L)).thenReturn(seller);
        UpdateSellerRequest request = new UpdateSellerRequest();
        request.setName("新姓名");
        request.setPhone("13900000001");
        // Act
        facade.update(20L, request);
        // Assert
        verify(sellers).update(eq(20L), any());
        verify(accounts).updateProfile(10L, "新姓名", "13900000001");
    }

    @Test
    void updateStatusConvertsCodeToEnum() {
        facade.updateStatus(20L, 0);
        verify(sellers).updateStatus(20L, UserStatusEnum.DISABLED);
    }

    @Test
    void invalidAndNullStatusNeverReachDomain() {
        for (Integer status : java.util.Arrays.asList(null, -1, 2)) {
            BizException exception = assertThrows(BizException.class,
                    () -> facade.updateStatus(20L, status));
            assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), exception.getCode());
        }
        verifyNoInteractions(sellers);
    }
}
