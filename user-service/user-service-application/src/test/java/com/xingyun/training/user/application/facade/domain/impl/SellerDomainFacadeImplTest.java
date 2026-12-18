package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Tests Seller domain facade account information enrichment. */
class SellerDomainFacadeImplTest {

    private final SellerRepository sellerRepository = mock(SellerRepository.class);
    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final SellerDomainFacadeImpl facade = new SellerDomainFacadeImpl(sellerRepository, accountRepository);

    @Test
    void pageEnrichesSellerAccountInfoInOneBatch() {
        // Arrange
        Seller seller1 = seller(1L, 10L);
        Seller seller2 = seller(2L, 20L);
        Account account1 = account(10L, "seller10");
        Account account2 = account(20L, "seller20");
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
    void shouldUpdateStatusAfterSellerExists() {
        // Arrange
        Seller seller = seller(1L, 10L);
        when(sellerRepository.findById(1L)).thenReturn(Optional.of(seller));

        // Act
        facade.updateStatus(1L, UserStatusEnum.DISABLED);

        // Assert
        verify(sellerRepository).findById(1L);
        verify(sellerRepository).updateStatus(1L, UserStatusEnum.DISABLED);
    }

    @Test
    void shouldRejectNullStatusBeforeQueryingSeller() {
        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.updateStatus(1L, null));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), exception.getCode());
        verifyNoInteractions(sellerRepository, accountRepository);
    }

    @Test
    void pageSkipsAccountLookupForEmptySellerList() {
        // Arrange
        when(sellerRepository.page(1, 10, "missing", null))
                .thenReturn(PageResult.of(List.of(), 0L, 1, 10));

        // Act
        PageResult<Seller> result = facade.page(1, 10, "missing", null);

        // Assert
        assertEquals(0L, result.getTotal());
        verifyNoInteractions(accountRepository);
    }

    private Seller seller(long sellerId, long accountId) {
        Seller seller = new Seller();
        seller.setId(sellerId);
        seller.getAccountInfo().setAccountId(accountId);
        return seller;
    }

    private Account account(long accountId, String accountName) {
        Account account = new Account();
        account.setId(accountId);
        account.getAccountInfo().setAccountId(accountId);
        account.getAccountInfo().setAccount(accountName);
        return account;
    }
}
