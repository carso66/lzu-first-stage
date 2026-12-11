package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/** 验证卖家分页按当前页批量回填 AccountInfo。 */
class SellerDomainFacadeImplTest {

    @Test
    void fillsAccountInfoInOneBatchAndKeepsPageMetadata() {
        SellerRepository sellers = mock(SellerRepository.class);
        AccountRepository accounts = mock(AccountRepository.class);
        SellerDomainFacadeImpl facade = new SellerDomainFacadeImpl(sellers, accounts);
        Seller seller = new Seller();
        seller.getAccountInfo().setAccountId(4L);
        Account account = new Account();
        account.setId(4L);
        account.getAccountInfo().setAccountId(4L);
        account.getAccountInfo().setName("account-name");
        when(sellers.page(2, 1, "shop", 1)).thenReturn(PageResult.of(List.of(seller), 3, 2, 1));
        when(accounts.findByIds(List.of(4L))).thenReturn(List.of(account));

        var result = facade.page(2, 1, "shop", 1);

        assertEquals(3L, result.getTotal());
        assertEquals(2, result.getPage());
        assertSame(account.getAccountInfo(), result.getList().getFirst().getAccountInfo());
        verify(accounts).findByIds(List.of(4L));
        verifyNoMoreInteractions(accounts);
    }
}
