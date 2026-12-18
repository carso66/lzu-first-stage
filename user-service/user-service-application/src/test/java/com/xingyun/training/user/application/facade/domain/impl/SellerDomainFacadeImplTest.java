package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SellerDomainFacadeImplTest {

    private final SellerRepository sellerRepository = mock(SellerRepository.class);
    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final SellerDomainFacadeImpl facade = new SellerDomainFacadeImpl(sellerRepository, accountRepository);

    @Test
    void shouldBatchEnrichSellerPageWithAccountInfo() {
        // Arrange
        Seller seller = new Seller();
        seller.getAccountInfo().setAccountId(21L);
        Account account = new Account();
        account.setId(21L);
        account.getAccountInfo().setAccount("seller-account");
        when(sellerRepository.page(1, 10, null, null))
                .thenReturn(PageResult.of(List.of(seller), 1, 1, 10));
        when(accountRepository.findByIds(List.of(21L))).thenReturn(List.of(account));

        // Act
        PageResult<Seller> result = facade.page(1, 10, null, null);

        // Assert
        assertEquals("seller-account", result.getList().get(0).getAccountInfo().getAccount());
        verify(accountRepository).findByIds(List.of(21L));
    }

    @Test
    void shouldThrowSellerNotFoundWhenIdDoesNotExist() {
        // Arrange
        when(sellerRepository.findById(9L)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.getById(9L));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(accountRepository);
    }
}
