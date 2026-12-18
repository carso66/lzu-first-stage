package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountQueryFacadeImplTest {

    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final AccountQueryFacadeImpl facade = new AccountQueryFacadeImpl(accountDomainFacade);

    @Test
    void shouldConvertAccountPageAndPreservePagination() {
        // Arrange
        Account account = new Account();
        account.setId(11L);
        account.getAccountInfo().setAccount("account01");
        account.getAccountInfo().setName("Account");
        account.getAccountInfo().setPhone(Phone.of("13800000001"));
        account.getAccountInfo().setStatus(UserStatusEnum.ENABLED);
        account.getAccountInfo().setRole(UserTypeEnum.BUYER);
        when(accountDomainFacade.page(2, 5, "account", 1))
                .thenReturn(PageResult.of(List.of(account), 8, 2, 5));

        // Act
        PageResult<AccountResponse> result = facade.page(2, 5, "account", 1);

        // Assert
        assertEquals(8, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(5, result.getSize());
        assertEquals(11L, result.getList().get(0).getAccountId());
        assertEquals("138****0001", result.getList().get(0).getPhone());
        verify(accountDomainFacade).page(2, 5, "account", 1);
    }
}
