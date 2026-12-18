package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 分页查询：检查响应转换、脱敏和分页信息，包含空页。 */
class AccountQueryFacadeImplTest {
    private final AccountDomainFacade domain = mock(AccountDomainFacade.class);
    private final AccountQueryFacadeImpl facade = new AccountQueryFacadeImpl(domain);

    @Test
    void pagePreservesMetadataAndMasksPhone() {
        // Arrange：只有一条记录，但总数为 11，当前是第 2 页。
        Account item = new Account();
        item.setId(7L);
        item.getAccountInfo().setAccount("account01");
        item.getAccountInfo().setPhone(com.xingyun.training.user.domain.aggregate.account.valueobject.Phone.of("13800000001"));
        when(domain.page(2, 10, "abc", 1))
                .thenReturn(PageResult.of(List.of(item), 11L, 2, 10));
        // Act
        PageResult<AccountResponse> result = facade.page(2, 10, "abc", 1);
        // Assert
        assertEquals(11L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(1, result.getList().size());
        assertEquals(7L, result.getList().get(0).getAccountId());
        assertEquals("138****0001", result.getList().get(0).getPhone());
        verify(domain).page(2, 10, "abc", 1);
    }

    @Test
    void emptyPageStillPreservesMetadata() {
        when(domain.page(3, 5, "none", null))
                .thenReturn(PageResult.of(List.of(), 0L, 3, 5));
        PageResult<AccountResponse> result = facade.page(3, 5, "none", null);
        assertTrue(result.getList().isEmpty());
        assertEquals(0L, result.getTotal());
        assertEquals(3, result.getPage());
        assertEquals(5, result.getSize());
    }

    @Test
    void detailReturnsConvertedId() {
        Account item = new Account();
        item.setId(7L);
        when(domain.getById(7L)).thenReturn(item);
        assertEquals(7L, facade.detail(7L).getAccountId());
    }
}
