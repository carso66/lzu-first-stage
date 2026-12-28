package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：SellerDomainFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class SellerDomainFacadeImplTest {

    private static final long SELLER_ID = 1L;
    private static final long ACCOUNT_ID = 10L;

    private final SellerRepository sellerRepository = mock(SellerRepository.class);
    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final SellerDomainFacadeImpl facade = new SellerDomainFacadeImpl(sellerRepository, accountRepository);

    /**
     * 构造测试用的卖家聚合根。
     */
    private Seller seller(Long sellerId, Long accountId) {
        Seller seller = new Seller();
        seller.setId(sellerId);
        seller.getAccountInfo().setAccountId(accountId);
        seller.getSellerInfo().setName("李四");
        seller.getSellerInfo().setPhone("13800000002");
        seller.getSellerInfo().setShopName("兰州优选旗舰店");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        return seller;
    }

    /**
     * 构造测试用的账号聚合根。
     */
    private Account account(Long id, Long accountId, String accountName) {
        Account account = new Account();
        account.setId(id);
        account.getAccountInfo().setAccountId(accountId);
        account.getAccountInfo().setAccount(accountName);
        account.getAccountInfo().setName("账号名称");
        account.getAccountInfo().setRole(UserTypeEnum.SELLER);
        return account;
    }

    @Test
    void shouldUpdateStatusWhenSellerExists() {
        // Arrange
        Seller seller = seller(SELLER_ID, ACCOUNT_ID);
        Account account = account(ACCOUNT_ID, ACCOUNT_ID, "seller10");
        when(sellerRepository.findById(SELLER_ID)).thenReturn(Optional.of(seller));
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));

        // Act
        facade.updateStatus(SELLER_ID, UserStatusEnum.DISABLED);

        // Assert
        verify(sellerRepository).findById(SELLER_ID);
        verify(accountRepository).findById(ACCOUNT_ID);
        verify(sellerRepository).updateStatus(SELLER_ID, UserStatusEnum.DISABLED);
    }

    @Test
    void shouldNotUpdateStatusWhenSellerMissing() {
        // Arrange
        when(sellerRepository.findById(SELLER_ID)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.updateStatus(SELLER_ID, UserStatusEnum.DISABLED));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), ex.getCode());
        verify(sellerRepository).findById(SELLER_ID);
        verify(sellerRepository, never()).updateStatus(anyLong(), any());
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldDelegateUpdateToRepository() {
        // Arrange
        Consumer<Seller> consumer = seller -> seller.getSellerInfo().setName("新名称");

        // Act
        facade.update(SELLER_ID, consumer);

        // Assert
        verify(sellerRepository).update(SELLER_ID, consumer);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldDelegateCreateToRepository() {
        // Arrange
        Seller seller = new Seller();
        when(sellerRepository.save(seller)).thenReturn(seller);

        // Act
        Seller result = facade.create(seller);

        // Assert
        assertSame(seller, result);
        verify(sellerRepository).save(seller);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldReturnEnrichedSellerById() {
        // Arrange
        Seller seller = seller(SELLER_ID, ACCOUNT_ID);
        Account account = account(ACCOUNT_ID, ACCOUNT_ID, "seller10");
        when(sellerRepository.findById(SELLER_ID)).thenReturn(Optional.of(seller));
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));

        // Act
        Seller result = facade.getById(SELLER_ID);

        // Assert
        assertSame(seller, result);
        assertSame(account.getAccountInfo(), result.getAccountInfo());
        verify(sellerRepository).findById(SELLER_ID);
        verify(accountRepository).findById(ACCOUNT_ID);
    }

    @Test
    void shouldThrowWhenSellerIdNotFound() {
        // Arrange
        when(sellerRepository.findById(SELLER_ID)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.getById(SELLER_ID));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), ex.getCode());
        verify(sellerRepository).findById(SELLER_ID);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldSkipAccountLookupWhenSellerHasNoAccountId() {
        // Arrange
        Seller seller = seller(SELLER_ID, null);
        when(sellerRepository.findById(SELLER_ID)).thenReturn(Optional.of(seller));

        // Act
        Seller result = facade.getById(SELLER_ID);

        // Assert
        assertSame(seller, result);
        verify(sellerRepository).findById(SELLER_ID);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldKeepMinimalAccountInfoWhenAccountMissing() {
        // Arrange
        Seller seller = seller(SELLER_ID, ACCOUNT_ID);
        when(sellerRepository.findById(SELLER_ID)).thenReturn(Optional.of(seller));
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.empty());

        // Act
        Seller result = facade.getById(SELLER_ID);

        // Assert
        assertEquals(ACCOUNT_ID, result.getAccountInfo().getAccountId());
        assertNull(result.getAccountInfo().getAccount());
        verify(accountRepository).findById(ACCOUNT_ID);
    }

    @Test
    void shouldReturnEnrichedSellerByAccountId() {
        // Arrange
        Seller seller = seller(SELLER_ID, ACCOUNT_ID);
        Account account = account(ACCOUNT_ID, ACCOUNT_ID, "seller10");
        when(sellerRepository.findByAccountId(ACCOUNT_ID)).thenReturn(Optional.of(seller));
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));

        // Act
        Seller result = facade.getByAccountId(ACCOUNT_ID);

        // Assert
        assertSame(seller, result);
        assertSame(account.getAccountInfo(), result.getAccountInfo());
        verify(sellerRepository).findByAccountId(ACCOUNT_ID);
        verify(accountRepository).findById(ACCOUNT_ID);
    }

    @Test
    void shouldThrowWhenSellerAccountIdNotFound() {
        // Arrange
        when(sellerRepository.findByAccountId(ACCOUNT_ID)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.getByAccountId(ACCOUNT_ID));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), ex.getCode());
        verify(sellerRepository).findByAccountId(ACCOUNT_ID);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void pageEnrichesSellersInSingleBatchWithoutNPlusOne() {
        // Arrange
        Seller seller1 = seller(1L, 10L);
        Seller seller2 = seller(2L, 20L);
        Account account1 = account(10L, 10L, "seller10");
        Account account2 = account(20L, 20L, "seller20");
        when(sellerRepository.page(1, 10, null, null))
                .thenReturn(PageResult.of(List.of(seller1, seller2), 2L, 1, 10));
        when(accountRepository.findByIds(anyCollection())).thenReturn(List.of(account1, account2));

        // Act
        PageResult<Seller> result = facade.page(1, 10, null, null);

        // Assert
        assertEquals(2L, result.getTotal());
        assertEquals("seller10", result.getList().get(0).getAccountInfo().getAccount());
        assertEquals("seller20", result.getList().get(1).getAccountInfo().getAccount());
        verify(accountRepository).findByIds(List.of(10L, 20L));
        verify(accountRepository, never()).findById(any());
    }

    @Test
    void pageSkipsBatchLookupWhenResultIsEmpty() {
        // Arrange
        when(sellerRepository.page(1, 10, "none", null))
                .thenReturn(PageResult.of(List.of(), 0L, 1, 10));

        // Act
        PageResult<Seller> result = facade.page(1, 10, "none", null);

        // Assert
        assertEquals(0L, result.getTotal());
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldSkipBatchLookupWhenSellersHaveNoAccountIds() {
        // Arrange
        Seller seller1 = seller(1L, null);
        Seller seller2 = seller(2L, null);
        when(sellerRepository.page(1, 10, "李", null))
                .thenReturn(PageResult.of(List.of(seller1, seller2), 2L, 1, 10));

        // Act
        PageResult<Seller> result = facade.page(1, 10, "李", null);

        // Assert
        assertEquals(2L, result.getTotal());
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldEnrichDistinctAccountIdsAndIgnoreUnusableAccounts() {
        // Arrange
        Seller seller1 = seller(1L, 10L);
        Seller seller2 = seller(2L, 10L);
        Seller seller3 = seller(3L, 20L);
        Seller seller4 = seller(4L, null);
        when(sellerRepository.page(1, 10, null, null))
                .thenReturn(PageResult.of(List.of(seller1, seller2, seller3, seller4), 4L, 1, 10));

        Account accountWithoutInfo = new Account();
        accountWithoutInfo.setId(10L);
        accountWithoutInfo.setAccountInfo(null);
        Account noIdAccount = new Account();
        noIdAccount.getAccountInfo().setAccountId(20L);
        noIdAccount.getAccountInfo().setAccount("seller20");
        Account account10 = account(10L, 10L, "seller10");
        when(accountRepository.findByIds(List.of(10L, 20L)))
                .thenReturn(Arrays.asList(null, accountWithoutInfo, noIdAccount, account10));

        // Act
        PageResult<Seller> result = facade.page(1, 10, null, null);

        // Assert
        assertEquals("seller10", result.getList().get(0).getAccountInfo().getAccount());
        assertSame(result.getList().get(0).getAccountInfo(), result.getList().get(1).getAccountInfo());
        assertEquals("seller20", result.getList().get(2).getAccountInfo().getAccount());
        assertNull(result.getList().get(3).getAccountInfo().getAccountId());
        verify(accountRepository).findByIds(List.of(10L, 20L));
        verify(accountRepository, never()).findById(any());
    }
}
