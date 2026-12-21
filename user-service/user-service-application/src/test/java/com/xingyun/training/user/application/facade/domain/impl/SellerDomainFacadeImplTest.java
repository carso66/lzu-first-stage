package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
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
    private final SellerRepository sellerRepository = mock(SellerRepository.class);  // 模拟卖家仓储，返回测试指定的数据
    private final AccountRepository accountRepository = mock(AccountRepository.class);  // 模拟账号仓储，返回测试指定的数据
    private final SellerDomainFacadeImpl facade =
            new SellerDomainFacadeImpl(sellerRepository, accountRepository);  // 真正被测试的业务对象，只从实际业务代码

    /* 按照卖家 ID 查询时，应当补齐账号信息 */
    @Test
    void getByIdEnrichesAccountInfo() {
        // Arrange：准备业务场景
        Seller seller = new Seller();
        seller.setId(7L);
        seller.getAccountInfo().setAccountId(70L);

        Account account = new Account();
        account.setId(70L);
        account.getAccountInfo().setAccountId(70L);
        account.getAccountInfo().setAccount("seller70");

        // Arrange: 给模拟仓储打桩
        when(sellerRepository.findById(7L)).thenReturn(Optional.of(seller));
        when(accountRepository.findById(70L)).thenReturn(Optional.of(account));

        // Act：只从被测业务方法
        Seller result = facade.getById(7L);

        // Assert：断言，检查结果和调用
        assertEquals(Long.valueOf(7L), result.getId());
        assertEquals("seller70", result.getAccountInfo().getAccount());
        assertSame(account.getAccountInfo(), result.getAccountInfo());  // 要求两边引用的是同一个对象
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

    /* 分页查询后，能够通过批量查询补齐账号信息，并按账号 ID 正确匹配 */
    @Test
    void pageEnrichesAccountsInSingleBatch() {
        // Arrange（准备阶段）
        // 构造两个卖家，AccountInfo.accountId 分别为 70 和 80（只设置 accountId字段，没有设置 account 字段
        Seller seller1 = new Seller();
        seller1.getAccountInfo().setAccountId(70L);
        Seller seller2 = new Seller();
        seller2.getAccountInfo().setAccountId(80L);

        // 构造两个账号，各自 account字段为 "seller70" "seller80"
        Account account1 = new Account();
        account1.setId(70L);
        account1.getAccountInfo().setAccountId(70L);
        account1.getAccountInfo().setAccount("seller70");
        Account account2 = new Account();
        account2.setId(80L);
        account2.getAccountInfo().setAccountId(80L);
        account2.getAccountInfo().setAccount("seller80");

        // 打桩阶段（两个仓储的返回值）
        when(sellerRepository.page(1, 10, null, null))
                .thenReturn(PageResult.of(List.of(seller1, seller2), 2L, 1, 10));
        when(accountRepository.findByIds(List.of(70L, 80L)))
                .thenReturn(List.of(account2, account1));

        // Act（执行阶段）
        PageResult<Seller> result = facade.page(1, 10, null, null);

        // Assert（断言阶段）
        assertEquals(2L, result.getTotal());
        assertEquals("seller70", result.getList().get(0).getAccountInfo().getAccount());
        assertEquals("seller80", result.getList().get(1).getAccountInfo().getAccount());
        verify(accountRepository).findByIds(List.of(70L, 80L));
        verify(accountRepository, never()).findById(any());
    }

    @Test
    void pageSkipsAccountLookupWhenEmpty() {
        // Arrange
        when(sellerRepository.page(1, 10, "none", null))
                .thenReturn(PageResult.of(List.of(), 0L, 1, 10));

        // Act
        PageResult<Seller> result = facade.page(1, 10, "none", null);

        // Assert
        assertEquals(0L, result.getTotal());
        assertEquals(List.of(), result.getList());
        verifyNoInteractions(accountRepository);
    }


    /* 卖家资料为空时，方法正常返回，并且不查账号仓储 */
    @Test
    void pageSkipsLookupWhenAccountInfoIsNull() {
        // Arrange
        Seller seller = new Seller();
        seller.setAccountInfo(null);

        when(sellerRepository.page(1, 10, null, null))
                .thenReturn(PageResult.of(List.of(seller), 1L, 1, 10));

        // Act
        PageResult<Seller> result = facade.page(1, 10, null, null);

        // Assert
        assertSame(seller, result.getList().get(0));
        verifyNoInteractions(accountRepository);
    }

    /* 没有有效编号时，就不应该调用账号仓储 */
    @Test
    void pageSkipLookupWhenAccountIdIsNull() {
        // Arrange
        Seller seller = new Seller();
        seller.getAccountInfo().setAccountId(null);

        when(sellerRepository.page(1, 10, null, null))
                .thenReturn(PageResult.of(List.of(seller), 1L, 1, 10));

        // Act
        PageResult<Seller> result = facade.page(1, 10, null, null);

        // Assert
        assertSame(seller, result.getList().get(0));
        verifyNoInteractions(accountRepository);
    }

    @Test
    void getByAccountIdEnrichAccountInfo() {
        // Arrange: 卖家编号和账号编号故意不同
        Seller seller = new Seller();
        seller.setId(7L);
        seller.getAccountInfo().setAccountId(70L);

        Account account = new Account();
        account.setId(70L);
        account.getAccountInfo().setAccountId(70L);
        account.getAccountInfo().setAccount("seller70");

        when(sellerRepository.findByAccountId(70L))
                .thenReturn(Optional.of(seller));
        when(accountRepository.findById(70L))
                .thenReturn(Optional.of(account));

        // Act
        Seller result = facade.getByAccountId(70L);

        // Assert
        assertEquals(Long.valueOf(7L), result.getId());
        assertEquals(Long.valueOf(70L),
                result.getAccountInfo().getAccountId());
        assertEquals("seller70", result.getAccountInfo().getAccount());
        assertSame(account.getAccountInfo(), result.getAccountInfo());

        verify(sellerRepository).findByAccountId(70L);
        verify(sellerRepository, never()).findById(any());
        verify(accountRepository).findById(70L);
    }

    @Test
    void getByAccountIdThrowsWhenSellerDoesNotExist() {
        // Arrange
        when(sellerRepository.findByAccountId(999L))
                .thenReturn(Optional.empty());

        // Act
        BizException exception = assertThrows(
                BizException.class,
                () -> facade.getByAccountId(999L)
        );

        // Assert
        assertEquals(
                UserServiceErrorCode.SELLER_NOT_FOUND.getCode(),
                exception.getCode()
        );
        verify(sellerRepository).findByAccountId(999L);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void updateStatusDelegatesWhenSellerExists() {
        // Arrange
        Seller seller = new Seller();
        seller.setId(7L);
        seller.getAccountInfo().setAccountId(70L);
        when(sellerRepository.findById(7L)).thenReturn(Optional.of(seller));
        when(accountRepository.findById(70L)).thenReturn(Optional.empty());

        // Act
        facade.updateStatus(7L, UserStatusEnum.DISABLED);

        // Assert
        verify(sellerRepository).findById(7L);
        verify(sellerRepository).updateStatus(7L, UserStatusEnum.DISABLED);
    }

    @Test
    void updateStatusRejectsMissingSeller() {
        // Arrange
        when(sellerRepository.findById(999L)).thenReturn(Optional.empty());

        // Act
        BizException exception = assertThrows(BizException.class,
                () -> facade.updateStatus(999L, UserStatusEnum.DISABLED)
                );

        // Assert
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), exception.getCode());
        verify(sellerRepository, never()).updateStatus(any(), any());
        verifyNoInteractions(accountRepository);
    }
}
