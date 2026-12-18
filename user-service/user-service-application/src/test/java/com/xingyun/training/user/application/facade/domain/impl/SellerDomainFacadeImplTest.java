package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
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

/**
 * <p> @description 单元测试：SellerDomainFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class SellerDomainFacadeImplTest {

    private static final long SELLER_ID = 10L;
    private static final long ACCOUNT_ID = 100L;

    private final SellerRepository sellerRepository = mock(SellerRepository.class);
    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final SellerDomainFacadeImpl facade = new SellerDomainFacadeImpl(sellerRepository, accountRepository);

    private Seller sellerWithAccountId(long sellerId, long accountId) {
        Seller seller = new Seller();
        seller.setId(sellerId);
        seller.getAccountInfo().setAccountId(accountId);
        return seller;
    }

    private Account accountWith(long accountId, String account) {
        Account result = new Account();
        result.setId(accountId);
        result.getAccountInfo().setAccountId(accountId);
        result.getAccountInfo().setAccount(account);
        return result;
    }

    @Test
    void createShouldDelegateToRepository() {
        // Arrange
        Seller seller = new Seller();
        when(sellerRepository.save(seller)).thenReturn(seller);

        // Act
        Seller result = facade.create(seller);

        // Assert
        assertEquals(seller, result);
        verify(sellerRepository).save(seller);
    }

    @Test
    void getByIdShouldEnrichAccountInfo() {
        // Arrange
        Seller seller = sellerWithAccountId(SELLER_ID, ACCOUNT_ID);
        when(sellerRepository.findById(SELLER_ID)).thenReturn(Optional.of(seller));
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(accountWith(ACCOUNT_ID, "seller100")));

        // Act
        Seller result = facade.getById(SELLER_ID);

        // Assert
        assertEquals("seller100", result.getAccountInfo().getAccount());
        verify(accountRepository).findById(ACCOUNT_ID);
    }

    @Test
    void getByIdShouldThrowWhenNotFound() {
        // Arrange
        when(sellerRepository.findById(SELLER_ID)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.getById(SELLER_ID));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(accountRepository);
    }

    @Test
    void pageShouldEnrichAllSellersInSingleBatchWithoutNPlusOne() {
        // Arrange
        Seller seller1 = sellerWithAccountId(1L, 10L);
        Seller seller2 = sellerWithAccountId(2L, 20L);
        when(sellerRepository.page(1, 10, null, null))
                .thenReturn(PageResult.of(List.of(seller1, seller2), 2L, 1, 10));
        when(accountRepository.findByIds(anyCollection()))
                .thenReturn(List.of(accountWith(10L, "seller10"), accountWith(20L, "seller20")));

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
    void pageShouldSkipBatchLookupWhenResultIsEmpty() {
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
    void updateStatusShouldCheckExistenceThenDelegate() {
        // Arrange
        Seller seller = new Seller();
        seller.setId(SELLER_ID);
        when(sellerRepository.findById(SELLER_ID)).thenReturn(Optional.of(seller));

        // Act
        facade.updateStatus(SELLER_ID, UserStatusEnum.DISABLED);

        // Assert
        verify(sellerRepository).updateStatus(SELLER_ID, UserStatusEnum.DISABLED);
    }
}
