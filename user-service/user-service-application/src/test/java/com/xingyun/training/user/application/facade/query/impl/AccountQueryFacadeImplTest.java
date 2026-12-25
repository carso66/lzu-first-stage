package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：AccountQueryFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class AccountQueryFacadeImplTest {

    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final AccountQueryFacadeImpl facade = new AccountQueryFacadeImpl(accountDomainFacade);

    private Account account() {
        Account account = new Account();
        account.setId(1L);
        account.getAccountInfo().setAccountId(1L);
        account.getAccountInfo().setAccount("buyer01");
        account.getAccountInfo().setName("张三");
        account.getAccountInfo().setPhone(Phone.of("13800000001"));
        account.getAccountInfo().setStatus(UserStatusEnum.ENABLED);
        account.getAccountInfo().setRole(UserTypeEnum.BUYER);
        return account;
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    void detailShouldReturnMappedResponse() {
        // Arrange
        UserContextHolder.set(new UserContext(1L, 1L, "BUYER", "张三"));
        when(accountDomainFacade.getById(1L)).thenReturn(account());

        // Act
        AccountResponse response = facade.detail(1L);

        // Assert
        assertEquals(1L, response.getAccountId());
        assertEquals("buyer01", response.getAccount());
        assertEquals("张三", response.getName());
        assertEquals("138****0001", response.getPhone());
        assertEquals(UserStatusEnum.ENABLED.getCode(), response.getStatus());
        assertEquals("BUYER", response.getRole());
        verify(accountDomainFacade).getById(1L);
    }

    @Test
    void detailShouldRejectWhenNotLoggedIn() {
        // Arrange
        UserContextHolder.clear();

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.detail(1L));

        // Assert
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(accountDomainFacade);
    }

    @Test
    void detailShouldRejectWhenOperatingOthersAccount() {
        // Arrange
        UserContextHolder.set(new UserContext(2L, 2L, "BUYER", "李四"));

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.detail(1L));

        // Assert
        assertEquals(UserServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(accountDomainFacade);
    }

    @Test
    void pageShouldNormalizeAndDelegate() {
        // Arrange
        when(accountDomainFacade.page(1, 10, "keyword", null))
                .thenReturn(PageResult.of(List.of(account()), 1L, 1, 10));

        // Act
        PageResult<AccountResponse> result = facade.page(0, 0, " keyword ", null);

        // Assert
        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(1, result.getList().size());
        assertEquals("buyer01", result.getList().get(0).getAccount());
        assertEquals("138****0001", result.getList().get(0).getPhone());
        verify(accountDomainFacade).page(1, 10, "keyword", null);
    }

    @Test
    void pageShouldRejectInvalidStatus() {
        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.page(1, 10, null, 99));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
    }
}
