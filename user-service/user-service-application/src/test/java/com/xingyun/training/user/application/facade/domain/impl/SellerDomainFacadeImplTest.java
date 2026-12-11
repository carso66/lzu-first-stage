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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 验证卖家领域门面的关联账号回填和更新冲突。
 *
 * @author : 李松岩
 * @date : 2026-12-10
 **/
class SellerDomainFacadeImplTest {

    private final SellerRepository sellers = mock(SellerRepository.class);
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final SellerDomainFacadeImpl facade = new SellerDomainFacadeImpl(sellers, accounts);

    @Test
    void pageEnrichesAccountsInOneBatchAndKeepsMissingAccountId() {
        // Arrange
        Seller first = new Seller();
        first.getAccountInfo().setAccountId(10L);
        Seller second = new Seller();
        second.getAccountInfo().setAccountId(20L);
        Account account = new Account();
        account.setId(10L);
        account.getAccountInfo().setAccountId(10L);
        account.getAccountInfo().setAccount("seller10");
        when(sellers.page(2, 2, "shop", 1)).thenReturn(PageResult.of(List.of(first, second), 4, 2, 2));
        when(accounts.findByIds(List.of(10L, 20L))).thenReturn(List.of(account));

        // Act
        PageResult<Seller> result = facade.page(2, 2, "shop", 1);

        // Assert
        assertEquals(4, result.getTotal());
        assertSame(account.getAccountInfo(), result.getList().getFirst().getAccountInfo());
        assertEquals(20L, result.getList().get(1).getAccountInfo().getAccountId());
        verify(accounts).findByIds(List.of(10L, 20L));
        verify(accounts, never()).findById(anyLong());
    }

    @Test
    void detailByAccountIdReportsMissingSellerWithoutLookingUpAccount() {
        // Arrange
        when(sellers.findByAccountId(10L)).thenReturn(Optional.empty());

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.getByAccountId(10L));

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), error.getCode());
        verifyNoInteractions(accounts);
    }

    @Test
    void statusChangeReportsConflictUsingTheReadVersion() {
        // Arrange
        Seller seller = new Seller();
        seller.setVersion(7);
        when(sellers.findById(5L)).thenReturn(Optional.of(seller));
        when(sellers.updateStatus(5L, UserStatusEnum.DISABLED, 7)).thenReturn(0);

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.updateStatus(5L, UserStatusEnum.DISABLED));

        // Assert
        assertEquals(UserServiceErrorCode.CONFLICT.getCode(), error.getCode());
        verify(sellers).updateStatus(5L, UserStatusEnum.DISABLED, 7);
    }
}
