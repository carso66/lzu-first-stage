package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SellerDomainFacadeImplTest {
    private final SellerRepository sellerRepository = mock(SellerRepository.class);
    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final SellerDomainFacadeImpl facade =
            new SellerDomainFacadeImpl(sellerRepository, accountRepository);

    /* 详情测试：正常回填与记录不存在 */
    @Test
    void getByIdEnrichesAccountInfo() {
        // Arrange
        Seller seller = new Seller();
        seller.setId(7L);
        seller.getAccountInfo().setAccountId(70L);

        Account account = new Account();
        account.setId(70L);
        account.getAccountInfo().setAccountId(70L);
        account.getAccountInfo().setAccount("seller70");

        when(sellerRepository.findById(7L)).thenReturn(Optional.of(seller));
        when(accountRepository.findById(70L)).thenReturn(Optional.of(account));

        // Act
        Seller result = facade.getById(7L);

        // Assert
        assertEquals(Long.valueOf(7L), result.getId());
        assertEquals("seller70", result.getAccountInfo().getAccount());
        assertSame(account.getAccountInfo(), result.getAccountInfo());
        verify(accountRepository).findById(70L);
    }

    @Test
    void getByIdThrowsWhenSellerDoesNotExist() {
        // Arrange
        when(sellerRepository.findById(999L)).thenReturn(Optional.empty());

        // Act
        BizException exception = assertThrows(
                BizException.class, () -> facade.getById(999L));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), exception.getCode());
        verifyNoInteractions(accountRepository);
    }
}
