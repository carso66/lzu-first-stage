package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.converter.AccountConverter;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.query.AccountQueryFacade;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 读操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class AccountQueryFacadeImpl implements AccountQueryFacade {

    private final AccountDomainFacade accountDomainFacade;

    public AccountQueryFacadeImpl(AccountDomainFacade accountDomainFacade) {
        this.accountDomainFacade = accountDomainFacade;
    }

    /** 按账号 id 查询详情。 */
    @Override
    public AccountResponse detail(Long accountId) {
        return AccountConverter.INSTANCE.toResponse(accountDomainFacade.getById(accountId));
    }

    /** 分页查询。 */
    @Override
    public PageResult<AccountResponse> page(int page, int size, String keyword, Integer status) {
        PageResult<Account> accountPage = accountDomainFacade.page(page, size, keyword, status);
        List<AccountResponse> responseList = accountPage.getList().stream()
                .map(AccountConverter.INSTANCE::toResponse)
                .toList();
        return PageResult.of(responseList, accountPage.getTotal(), accountPage.getPage(), accountPage.getSize());
    }
}
