package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：AccountQueryFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-19
 **/
class AccountQueryFacadeImplTest {

    private final AccountDomainFacade accountDomainFacade = mock(AccountDomainFacade.class);
    private final AccountQueryFacadeImpl facade = new AccountQueryFacadeImpl(accountDomainFacade);

    @Test
    void shouldMapAccountPageToResponsesAndPreservePagingMetadata() {
        // Arrange
        Account buyer = buildAccount(1L, "buyer01", "张三", "13800000001",
                UserStatusEnum.ENABLED, UserTypeEnum.BUYER);
        Account seller = buildAccount(2L, "seller01", "李四", "13900000002",
                UserStatusEnum.DISABLED, UserTypeEnum.SELLER);
        when(accountDomainFacade.page(1, 10, "张", 1))
                .thenReturn(PageResult.of(List.of(buyer, seller), 2L, 1, 10));

        // Act
        PageResult<AccountResponse> result = facade.page(1, 10, "张", 1);

        // Assert
        verify(accountDomainFacade).page(1, 10, "张", 1);
        assertEquals(2L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(2, result.getList().size());

        AccountResponse first = result.getList().get(0);
        assertEquals(1L, first.getAccountId());
        assertEquals("buyer01", first.getAccount());
        assertEquals("张三", first.getName());
        assertEquals("138****0001", first.getPhone());
        assertEquals(UserStatusEnum.ENABLED.getCode(), first.getStatus());
        assertEquals("BUYER", first.getRole());

        AccountResponse second = result.getList().get(1);
        assertEquals(2L, second.getAccountId());
        assertEquals("seller01", second.getAccount());
        assertEquals("李四", second.getName());
        assertEquals("139****0002", second.getPhone());
        assertEquals(UserStatusEnum.DISABLED.getCode(), second.getStatus());
        assertEquals("SELLER", second.getRole());
    }

    @Test
    void shouldReturnEmptyPageWhenRepositoryHasNoAccounts() {
        // Arrange
        when(accountDomainFacade.page(2, 20, null, null))
                .thenReturn(PageResult.of(List.of(), 0L, 2, 20));

        // Act
        PageResult<AccountResponse> result = facade.page(2, 20, null, null);

        // Assert
        verify(accountDomainFacade).page(2, 20, null, null);
        assertEquals(0L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(20, result.getSize());
        assertTrue(result.getList().isEmpty());
    }

    @Test
    void shouldMapAccountDetailToResponse() {
        // Arrange
        Account account = buildAccount(1L, "buyer01", "张三", "13800000001",
                UserStatusEnum.ENABLED, UserTypeEnum.BUYER);
        when(accountDomainFacade.getById(1L)).thenReturn(account);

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
    void shouldPropagateAccountNotFoundWhenDetailMissing() {
        // Arrange
        when(accountDomainFacade.getById(999L))
                .thenThrow(new BizException(UserServiceErrorCode.ACCOUNT_NOT_FOUND));

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.detail(999L));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_NOT_FOUND.getCode(), ex.getCode());
        verify(accountDomainFacade).getById(999L);
    }

    /**
     * 构造测试用的账号聚合根。
     */
    private Account buildAccount(Long id, String account, String name, String phone,
                                 UserStatusEnum status, UserTypeEnum role) {
        Account entity = new Account();
        entity.setId(id);
        entity.getAccountInfo().setAccount(account);
        entity.getAccountInfo().setName(name);
        entity.getAccountInfo().setPhone(Phone.of(phone));
        entity.getAccountInfo().setStatus(status);
        entity.getAccountInfo().setRole(role);
        return entity;
    }
}
