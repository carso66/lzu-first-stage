package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.buyer.repository.BuyerRepository;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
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
 * <p> @description 单元测试：BuyerDomainFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-02
 **/
class BuyerDomainFacadeImplTest {

    private final BuyerRepository buyerRepository = mock(BuyerRepository.class);
    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final BuyerDomainFacadeImpl facade = new BuyerDomainFacadeImpl(buyerRepository, accountRepository);

    @Test
    void pageEnrichesBuyersInSingleBatchWithoutNPlusOne() {
        // Arrange
        Buyer buyer1 = new Buyer();
        buyer1.setId(1L);
        buyer1.getAccountInfo().setAccountId(10L);

        Buyer buyer2 = new Buyer();
        buyer2.setId(2L);
        buyer2.getAccountInfo().setAccountId(20L);

        Account account1 = new Account();
        account1.setId(10L);
        account1.getAccountInfo().setAccountId(10L);
        account1.getAccountInfo().setAccount("buyer10");

        Account account2 = new Account();
        account2.setId(20L);
        account2.getAccountInfo().setAccountId(20L);
        account2.getAccountInfo().setAccount("buyer20");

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
    void shouldUpdateStatusAfterBuyerExists() {
        // Arrange
        Buyer buyer = new Buyer();
        buyer.setId(1L);
        when(buyerRepository.findById(1L)).thenReturn(Optional.of(buyer));

        // Act
        facade.updateStatus(1L, UserStatusEnum.DISABLED);

        // Assert
        verify(buyerRepository).findById(1L);
        verify(buyerRepository).updateStatus(1L, UserStatusEnum.DISABLED);
    }

    @Test
    void shouldRejectNullStatusBeforeQueryingBuyer() {
        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.updateStatus(1L, null));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), exception.getCode());
        verifyNoInteractions(buyerRepository, accountRepository);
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
}
