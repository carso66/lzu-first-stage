package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.application.converter.AccountConverter;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.query.AccountQueryFacade;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.common.domain.constants.PageConstants;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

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

    /** 按账号 id 查询详情：仅本人可查看。 */
    @Override
    public AccountResponse detail(Long accountId) {
        UserContext current = UserContextHolder.get();
        if (current == null) {
            throw new BizException(UserServiceErrorCode.UNAUTHORIZED);
        }
        if (!Objects.equals(current.getAccountId(), accountId)) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }
        return AccountConverter.INSTANCE.toResponse(accountDomainFacade.getById(accountId));
    }

    /**
     * 分页查询：page/size 归一化、keyword 去空格、domain 查分页后逐条转 Response。
     */
    /** 留有问题 */
    @Override
    public PageResult<AccountResponse> page(int page, int size, String keyword, Integer status) {
        // TODO 第一周作业：参考 BuyerQueryFacadeImpl.page
        int normalizedPage = page < PageConstants.DEFAULT_PAGE ? PageConstants.DEFAULT_PAGE : page;
        int normalizedSize = size < PageConstants.MIN_SIZE
                ? PageConstants.DEFAULT_SIZE
                : Math.min(size, PageConstants.MAX_SIZE);
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        UserStatusEnum.from(status);
        PageResult<Account> result = accountDomainFacade.page(
                normalizedPage, normalizedSize, normalizedKeyword, status);
        List<AccountResponse> list = result.getList() == null
                ? List.of()
                : result.getList().stream().map(AccountConverter.INSTANCE::toResponse).toList();
        return PageResult.of(list, result.getTotal(), normalizedPage, normalizedSize);
    }
}
