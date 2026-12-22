package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.enums.buyer.CooperationStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.buyer.repository.BuyerRepository;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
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
 * <p> @description 单元测试：BuyerDomainFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-02
 **/
class BuyerDomainFacadeImplTest {

    private static final long BUYER_ID = 1L;
    private static final long ACCOUNT_ID = 10L;

    private final BuyerRepository buyerRepository = mock(BuyerRepository.class);
    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final BuyerDomainFacadeImpl facade = new BuyerDomainFacadeImpl(buyerRepository, accountRepository);

    /**
     * 构造测试用的买家聚合根。
     */
    private Buyer buyer(Long buyerId, Long accountId) {
        Buyer buyer = new Buyer();
        buyer.setId(buyerId);
        buyer.getAccountInfo().setAccountId(accountId);
        buyer.getBuyerInfo().setName("张三");
        buyer.getBuyerInfo().setPhone("13800000001");
        buyer.getBuyerInfo().setStatus(UserStatusEnum.ENABLED);
        buyer.getBuyerInfo().setCooperationStatus(CooperationStatusEnum.IN_PROGRESS.getCode());
        return buyer;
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
        account.getAccountInfo().setRole(UserTypeEnum.BUYER);
        return account;
    }

    @Test
    void shouldDelegateCreateToRepository() {
        // Arrange
        Buyer buyer = buyer(BUYER_ID, ACCOUNT_ID);
        when(buyerRepository.save(buyer)).thenReturn(buyer);

        // Act
        Buyer result = facade.create(buyer);

        // Assert
        assertSame(buyer, result);
        verify(buyerRepository).save(buyer);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldReturnEnrichedBuyerById() {
        // Arrange
        Buyer buyer = buyer(BUYER_ID, ACCOUNT_ID);
        Account account = account(ACCOUNT_ID, ACCOUNT_ID, "buyer10");
        when(buyerRepository.findById(BUYER_ID)).thenReturn(Optional.of(buyer));
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));

        // Act
        Buyer result = facade.getById(BUYER_ID);

        // Assert
        assertSame(buyer, result);
        assertSame(account.getAccountInfo(), result.getAccountInfo());
        verify(buyerRepository).findById(BUYER_ID);
        verify(accountRepository).findById(ACCOUNT_ID);
    }

    @Test
    void shouldThrowWhenBuyerIdNotFound() {
        // Arrange
        when(buyerRepository.findById(BUYER_ID)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.getById(BUYER_ID));

        // Assert
        assertEquals(UserServiceErrorCode.BUYER_NOT_FOUND.getCode(), ex.getCode());
        verify(buyerRepository).findById(BUYER_ID);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldSkipAccountLookupWhenBuyerHasNoAccountId() {
        // Arrange
        Buyer buyer = buyer(BUYER_ID, null);
        when(buyerRepository.findById(BUYER_ID)).thenReturn(Optional.of(buyer));

        // Act
        Buyer result = facade.getById(BUYER_ID);

        // Assert
        assertSame(buyer, result);
        verify(buyerRepository).findById(BUYER_ID);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldKeepMinimalAccountInfoWhenAccountMissing() {
        // Arrange
        Buyer buyer = buyer(BUYER_ID, ACCOUNT_ID);
        when(buyerRepository.findById(BUYER_ID)).thenReturn(Optional.of(buyer));
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.empty());

        // Act
        Buyer result = facade.getById(BUYER_ID);

        // Assert
        assertEquals(ACCOUNT_ID, result.getAccountInfo().getAccountId());
        assertNull(result.getAccountInfo().getAccount());
        verify(accountRepository).findById(ACCOUNT_ID);
    }

    @Test
    void shouldReturnEnrichedBuyerByAccountId() {
        // Arrange
        Buyer buyer = buyer(BUYER_ID, ACCOUNT_ID);
        Account account = account(ACCOUNT_ID, ACCOUNT_ID, "buyer10");
        when(buyerRepository.findByAccountId(ACCOUNT_ID)).thenReturn(Optional.of(buyer));
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));

        // Act
        Buyer result = facade.getByAccountId(ACCOUNT_ID);

        // Assert
        assertSame(buyer, result);
        assertSame(account.getAccountInfo(), result.getAccountInfo());
        verify(buyerRepository).findByAccountId(ACCOUNT_ID);
        verify(accountRepository).findById(ACCOUNT_ID);
    }

    @Test
    void shouldThrowWhenBuyerAccountIdNotFound() {
        // Arrange
        when(buyerRepository.findByAccountId(ACCOUNT_ID)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.getByAccountId(ACCOUNT_ID));

        // Assert
        assertEquals(UserServiceErrorCode.BUYER_NOT_FOUND.getCode(), ex.getCode());
        verify(buyerRepository).findByAccountId(ACCOUNT_ID);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldDelegateUpdateToRepository() {
        // Arrange
        Consumer<Buyer> consumer = buyer -> buyer.getBuyerInfo().setName("新名称");

        // Act
        facade.update(BUYER_ID, consumer);

        // Assert
        verify(buyerRepository).update(BUYER_ID, consumer);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldUpdateStatusWhenBuyerExists() {
        // Arrange
        Buyer buyer = buyer(BUYER_ID, ACCOUNT_ID);
        Account account = account(ACCOUNT_ID, ACCOUNT_ID, "buyer10");
        when(buyerRepository.findById(BUYER_ID)).thenReturn(Optional.of(buyer));
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));

        // Act
        facade.updateStatus(BUYER_ID, UserStatusEnum.DISABLED);

        // Assert
        verify(buyerRepository).findById(BUYER_ID);
        verify(accountRepository).findById(ACCOUNT_ID);
        verify(buyerRepository).updateStatus(BUYER_ID, UserStatusEnum.DISABLED);
    }

    @Test
    void shouldNotUpdateStatusWhenBuyerMissing() {
        // Arrange
        when(buyerRepository.findById(BUYER_ID)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.updateStatus(BUYER_ID, UserStatusEnum.DISABLED));

        // Assert
        assertEquals(UserServiceErrorCode.BUYER_NOT_FOUND.getCode(), ex.getCode());
        verify(buyerRepository).findById(BUYER_ID);
        verify(buyerRepository, never()).updateStatus(anyLong(), any());
        verifyNoInteractions(accountRepository);
    }

    @Test
    void pageEnrichesBuyersInSingleBatchWithoutNPlusOne() {
        // Arrange
        Buyer buyer1 = buyer(1L, 10L);
        Buyer buyer2 = buyer(2L, 20L);
        Account account1 = account(10L, 10L, "buyer10");
        Account account2 = account(20L, 20L, "buyer20");

        when(buyerRepository.page(1, 10, null, null))
                .thenReturn(PageResult.of(List.of(buyer1, buyer2), 2L, 1, 10));
        when(accountRepository.findByIds(anyCollection())).thenReturn(List.of(account1, account2));

        // Act
        PageResult<Buyer> result = facade.page(1, 10, null, null);

        // Assert
        assertEquals(2L, result.getTotal());
        assertEquals("buyer10", result.getList().get(0).getAccountInfo().getAccount());
        assertEquals("buyer20", result.getList().get(1).getAccountInfo().getAccount());
        verify(accountRepository).findByIds(List.of(10L, 20L));
        verify(accountRepository, never()).findById(any());
    }

    @Test
    void pageSkipsBatchLookupWhenResultIsEmpty() {
        // Arrange
        when(buyerRepository.page(1, 10, "none", null))
                .thenReturn(PageResult.of(List.of(), 0L, 1, 10));

        // Act
        PageResult<Buyer> result = facade.page(1, 10, "none", null);

        // Assert
        assertEquals(0L, result.getTotal());
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldSkipBatchLookupWhenBuyersHaveNoAccountIds() {
        // Arrange
        Buyer buyer1 = buyer(1L, null);
        Buyer buyer2 = buyer(2L, null);
        when(buyerRepository.page(1, 10, "张", null))
                .thenReturn(PageResult.of(List.of(buyer1, buyer2), 2L, 1, 10));

        // Act
        PageResult<Buyer> result = facade.page(1, 10, "张", null);

        // Assert
        assertEquals(2L, result.getTotal());
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldEnrichDistinctAccountIdsAndIgnoreUnusableAccounts() {
        // Arrange
        Buyer buyer1 = buyer(1L, 10L);
        Buyer buyer2 = buyer(2L, 10L);
        Buyer buyer3 = buyer(3L, 20L);
        Buyer buyer4 = buyer(4L, null);
        when(buyerRepository.page(1, 10, null, null))
                .thenReturn(PageResult.of(List.of(buyer1, buyer2, buyer3, buyer4), 4L, 1, 10));

        Account accountWithoutInfo = new Account();
        accountWithoutInfo.setId(10L);
        accountWithoutInfo.setAccountInfo(null);
        Account noIdAccount = new Account();
        noIdAccount.getAccountInfo().setAccountId(20L);
        noIdAccount.getAccountInfo().setAccount("buyer20");
        Account account10 = account(10L, 10L, "buyer10");
        when(accountRepository.findByIds(List.of(10L, 20L)))
                .thenReturn(Arrays.asList(null, accountWithoutInfo, noIdAccount, account10));

        // Act
        PageResult<Buyer> result = facade.page(1, 10, null, null);

        // Assert
        assertEquals("buyer10", result.getList().get(0).getAccountInfo().getAccount());
        assertSame(result.getList().get(0).getAccountInfo(), result.getList().get(1).getAccountInfo());
        assertEquals("buyer20", result.getList().get(2).getAccountInfo().getAccount());
        assertNull(result.getList().get(3).getAccountInfo().getAccountId());
        verify(accountRepository).findByIds(List.of(10L, 20L));
        verify(accountRepository, never()).findById(any());
    }
}
