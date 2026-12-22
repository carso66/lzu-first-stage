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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：SellerCmdFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class SellerCmdFacadeImplTest {

    private static final long SELLER_ID = 1L;
    private static final long ACCOUNT_ID = 10L;

    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final SellerDomainFacade sellerDomainFacade = mock(SellerDomainFacade.class);
    private final PasswordAbilityProvider passwordAbilityProvider = mock(PasswordAbilityProvider.class);
    private final PasswordAbility passwordAbility = mock(PasswordAbility.class);

    private final SellerCmdFacadeImpl facade = new SellerCmdFacadeImpl(
            accountDomainFacade, sellerDomainFacade, passwordAbilityProvider);

    @Test
    void shouldRegisterSellerWithEncodedPasswordAndSellerProfile() {
        // Arrange
        RegisterSellerRequest request = new RegisterSellerRequest();
        request.setAccount(" seller01 ");
        request.setPassword("123456");
        request.setName("李四");
        request.setPhone("13800000002");
        request.setShopName("兰州优选旗舰店");
        when(accountDomainFacade.getByAccount(" seller01 ")).thenReturn(null);
        when(passwordAbilityProvider.getDefault()).thenReturn(passwordAbility);
        when(passwordAbility.encode("123456")).thenReturn("encoded-hash");
        when(accountDomainFacade.create(any(Account.class))).thenAnswer(invocation -> {
            Account account = invocation.getArgument(0);
            account.setId(ACCOUNT_ID);
            account.getAccountInfo().setAccountId(ACCOUNT_ID);
            return account;
        });
        when(sellerDomainFacade.create(any(Seller.class))).thenAnswer(invocation -> {
            Seller seller = invocation.getArgument(0);
            seller.setId(SELLER_ID);
            seller.getSellerInfo().setSellerId(SELLER_ID);
            return seller;
        });

        // Act
        SellerResponse response = facade.register(request);

        // Assert
        verify(accountDomainFacade).getByAccount(" seller01 ");
        verify(passwordAbility).encode("123456");
        ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);
        verify(accountDomainFacade).create(accountCaptor.capture());
        Account createdAccount = accountCaptor.getValue();
        assertEquals("seller01", createdAccount.getAccountInfo().getAccount());
        assertEquals("encoded-hash", createdAccount.getAccountInfo().getPassword().getHash());
        assertEquals("李四", createdAccount.getAccountInfo().getName());
        assertEquals("13800000002", createdAccount.getAccountInfo().getPhone().getValue());
        assertEquals(UserStatusEnum.ENABLED, createdAccount.getAccountInfo().getStatus());
        assertEquals(UserTypeEnum.SELLER, createdAccount.getAccountInfo().getRole());

        ArgumentCaptor<Seller> sellerCaptor = ArgumentCaptor.forClass(Seller.class);
        verify(sellerDomainFacade).create(sellerCaptor.capture());
        Seller createdSeller = sellerCaptor.getValue();
        assertSame(createdAccount.getAccountInfo(), createdSeller.getAccountInfo());
        assertEquals("李四", createdSeller.getSellerInfo().getName());
        assertEquals("13800000002", createdSeller.getSellerInfo().getPhone());
        assertEquals("兰州优选旗舰店", createdSeller.getSellerInfo().getShopName());
        assertEquals(UserStatusEnum.ENABLED, createdSeller.getSellerInfo().getStatus());

        assertEquals(SELLER_ID, response.getSellerId());
        assertEquals(ACCOUNT_ID, response.getAccountId());
        assertEquals("李四", response.getName());
        assertEquals("138****0002", response.getPhone());
        assertEquals("兰州优选旗舰店", response.getShopName());
        assertEquals(UserStatusEnum.ENABLED.getCode(), response.getStatus());
    }

    @Test
    void shouldRejectRegisterWhenAccountAlreadyExists() {
        // Arrange
        RegisterSellerRequest request = new RegisterSellerRequest();
        request.setAccount("seller01");
        request.setPassword("123456");
        request.setName("李四");
        request.setPhone("13800000002");
        request.setShopName("兰州优选旗舰店");
        when(accountDomainFacade.getByAccount("seller01")).thenReturn(new Account());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.register(request));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_EXISTS.getCode(), ex.getCode());
        verify(accountDomainFacade).getByAccount("seller01");
        verify(accountDomainFacade, never()).create(any(Account.class));
        verifyNoInteractions(sellerDomainFacade, passwordAbilityProvider);
    }

    @Test
    void shouldNotRegisterWhenPasswordAbilityIsMissing() {
        // Arrange
        RegisterSellerRequest request = new RegisterSellerRequest();
        request.setAccount("seller01");
        request.setPassword("123456");
        request.setName("李四");
        request.setPhone("13800000002");
        request.setShopName("兰州优选旗舰店");
        when(accountDomainFacade.getByAccount("seller01")).thenReturn(null);
        when(passwordAbilityProvider.getDefault())
                .thenThrow(new BizException(UserServiceErrorCode.PASSWORD_ABILITY_NOT_FOUND));

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.register(request));

        // Assert
        assertEquals(UserServiceErrorCode.PASSWORD_ABILITY_NOT_FOUND.getCode(), ex.getCode());
        verify(accountDomainFacade).getByAccount("seller01");
        verify(accountDomainFacade, never()).create(any(Account.class));
        verifyNoInteractions(sellerDomainFacade);
    }

    @Test
    void shouldUpdateProfileThroughConsumerAndReturnRefreshedSeller() {
        // Arrange
        Seller seller = seller();
        UpdateSellerRequest request = new UpdateSellerRequest();
        request.setName("王五");
        request.setPhone("13900000003");
        request.setShopName("新店铺");
        when(sellerDomainFacade.getById(SELLER_ID)).thenReturn(seller);
        doAnswer(invocation -> {
            Consumer<Seller> consumer = invocation.getArgument(1);
            consumer.accept(seller);
            return null;
        }).when(sellerDomainFacade).update(eq(SELLER_ID), any());

        // Act
        SellerResponse response = facade.update(SELLER_ID, request);

        // Assert
        assertEquals("王五", seller.getSellerInfo().getName());
        assertEquals("13900000003", seller.getSellerInfo().getPhone());
        assertEquals("新店铺", seller.getSellerInfo().getShopName());
        assertEquals(UserStatusEnum.ENABLED, seller.getSellerInfo().getStatus());
        assertEquals("王五", response.getName());
        assertEquals("139****0003", response.getPhone());
        assertEquals("新店铺", response.getShopName());
        verify(sellerDomainFacade).update(eq(SELLER_ID), any());
        verify(sellerDomainFacade).getById(SELLER_ID);
        verifyNoInteractions(accountDomainFacade, passwordAbilityProvider);
    }

    @Test
    void shouldIgnoreBlankFieldsWhenUpdatingProfile() {
        // Arrange
        Seller seller = seller();
        UpdateSellerRequest request = new UpdateSellerRequest();
        request.setName("   ");
        request.setPhone("");
        request.setShopName(null);
        when(sellerDomainFacade.getById(SELLER_ID)).thenReturn(seller);
        doAnswer(invocation -> {
            Consumer<Seller> consumer = invocation.getArgument(1);
            consumer.accept(seller);
            return null;
        }).when(sellerDomainFacade).update(eq(SELLER_ID), any());

        // Act
        facade.update(SELLER_ID, request);

        // Assert
        assertEquals("李四", seller.getSellerInfo().getName());
        assertEquals("13800000002", seller.getSellerInfo().getPhone());
        assertEquals("兰州优选旗舰店", seller.getSellerInfo().getShopName());
        verify(sellerDomainFacade).update(eq(SELLER_ID), any());
        verify(sellerDomainFacade).getById(SELLER_ID);
    }

    @Test
    void shouldUpdateStatusWhenStatusIsValid() {
        // Act
        facade.updateStatus(SELLER_ID, UserStatusEnum.DISABLED.getCode());

        // Assert
        verify(sellerDomainFacade).updateStatus(SELLER_ID, UserStatusEnum.DISABLED);
        verifyNoInteractions(accountDomainFacade, passwordAbilityProvider);
    }

    @Test
    void shouldThrowWhenStatusIsNull() {
        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.updateStatus(SELLER_ID, null));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(sellerDomainFacade, accountDomainFacade, passwordAbilityProvider);
    }

    @Test
    void shouldThrowWhenStatusIsUnknown() {
        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.updateStatus(SELLER_ID, 9));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(sellerDomainFacade, accountDomainFacade, passwordAbilityProvider);
    }

    /**
     * 构造测试用的卖家聚合根。
     */
    private Seller seller() {
        Seller seller = new Seller();
        seller.setId(SELLER_ID);
        seller.getAccountInfo().setAccountId(ACCOUNT_ID);
        seller.getAccountInfo().setAccount("seller01");
        seller.getAccountInfo().setName("李四");
        seller.getAccountInfo().setStatus(UserStatusEnum.ENABLED);
        seller.getAccountInfo().setRole(UserTypeEnum.SELLER);
        seller.getSellerInfo().setSellerId(SELLER_ID);
        seller.getSellerInfo().setName("李四");
        seller.getSellerInfo().setPhone("13800000002");
        seller.getSellerInfo().setShopName("兰州优选旗舰店");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        return seller;
    }
}
