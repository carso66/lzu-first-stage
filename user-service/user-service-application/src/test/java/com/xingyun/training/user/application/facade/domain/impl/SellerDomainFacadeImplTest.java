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
import java.util.function.Consumer;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 检查仓储调用、记录不存在，以及单条/批量账号信息回填。 */
class SellerDomainFacadeImplTest {
    private final SellerRepository sellers = mock(SellerRepository.class);
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final SellerDomainFacadeImpl facade = new SellerDomainFacadeImpl(sellers, accounts);

    private Seller seller(long id, long accountId) {
        Seller seller = new Seller();
        seller.setId(id);
        seller.getAccountInfo().setAccountId(accountId);
        return seller;
    }

    private Account account(long id) {
        Account account = new Account();
        account.setId(id);
        account.getAccountInfo().setAccountId(id);
        account.getAccountInfo().setAccount("seller" + id);
        return account;
    }

    @Test
    void createReturnsSavedSeller() {
        Seller seller = seller(1L, 10L);
        when(sellers.save(seller)).thenReturn(seller);
        assertSame(seller, facade.create(seller));
    }

    @Test
    void getByIdEnrichesAccountInformation() {
        Seller seller = seller(1L, 10L);
        Account account = account(10L);
        when(sellers.findById(1L)).thenReturn(Optional.of(seller));
        when(accounts.findById(10L)).thenReturn(Optional.of(account));
        assertSame(account.getAccountInfo(), facade.getById(1L).getAccountInfo());
    }

    @Test
    void getByAccountIdEnrichesAccountInformation() {
        when(sellers.findByAccountId(10L)).thenReturn(Optional.of(seller(1L, 10L)));
        when(accounts.findById(10L)).thenReturn(Optional.of(account(10L)));
        assertEquals("seller10", facade.getByAccountId(10L).getAccountInfo().getAccount());
    }

    @Test
    void missingSellerReturnsSpecificError() {
        when(sellers.findById(1L)).thenReturn(Optional.empty());
        when(sellers.findByAccountId(10L)).thenReturn(Optional.empty());
        BizException byId = assertThrows(BizException.class, () -> facade.getById(1L));
        BizException byAccount = assertThrows(BizException.class, () -> facade.getByAccountId(10L));
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), byId.getCode());
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), byAccount.getCode());
        verifyNoInteractions(accounts);
    }

    @Test
    void updatePassesTheModificationToRepository() {
        Consumer<Seller> change = seller -> seller.getSellerInfo().setShopName("新店铺");
        facade.update(1L, change);
        verify(sellers).update(1L, change);
    }

    @Test
    void statusChangeChecksExistenceBeforeWriting() {
        when(sellers.findById(1L)).thenReturn(Optional.of(new Seller()));
        facade.updateStatus(1L, UserStatusEnum.DISABLED);
        verify(sellers).updateStatus(1L, UserStatusEnum.DISABLED);
    }

    @Test
    void missingSellerCannotBeDisabled() {
        when(sellers.findById(1L)).thenReturn(Optional.empty());
        assertThrows(BizException.class, () -> facade.updateStatus(1L, UserStatusEnum.DISABLED));
        verify(sellers, never()).updateStatus(any(), any());
    }

    @Test
    void pageEnrichesAccountsInOneBatch() {
        // 两条卖家只做一次批量账号查询，避免逐条查询。
        when(sellers.page(2, 10, null, 1)).thenReturn(
                PageResult.of(List.of(seller(1, 10), seller(2, 20)), 12L, 2, 10));
        when(accounts.findByIds(List.of(10L, 20L))).thenReturn(List.of(account(10), account(20)));
        PageResult<Seller> result = facade.page(2, 10, null, 1);
        assertEquals("seller10", result.getList().get(0).getAccountInfo().getAccount());
        assertEquals("seller20", result.getList().get(1).getAccountInfo().getAccount());
        assertEquals(12L, result.getTotal());
        verify(accounts).findByIds(List.of(10L, 20L));
        verify(accounts, never()).findById(any());
    }

    @Test
    void emptyPageDoesNotQueryAccounts() {
        when(sellers.page(1, 10, null, null)).thenReturn(PageResult.of(List.of(), 0, 1, 10));
        assertTrue(facade.page(1, 10, null, null).getList().isEmpty());
        verifyNoInteractions(accounts);
    }
}
