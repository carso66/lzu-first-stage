package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.service.AccountDomainService;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import org.springframework.stereotype.Service;

/**
 * <p> @description 领域门面，编排领域能力。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class AccountDomainFacadeImpl implements AccountDomainFacade {

    private final AccountRepository accountRepository;

    public AccountDomainFacadeImpl(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    /** 按登录账号查询账号聚合（不存在返回 null）。 */
    @Override
    public Account getByAccount(String account) {
        return accountRepository.findByAccount(account).orElse(null);
    }

    /** 按 id 查询。 */
    @Override
    public Account getById(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new BizException(UserServiceErrorCode.ACCOUNT_NOT_FOUND));
    }

    /** 创建。 */
    @Override
    public Account create(Account account) {
        return accountRepository.save(account);
    }

    /** 修改状态。 */
    @Override
    public void updateStatus(Long id, UserStatusEnum status) {
        Account account = getById(id);
        if (accountRepository.updateStatus(id, status, account.getVersion()) == 0) {
            throw new BizException(UserServiceErrorCode.CONFLICT);
        }
    }

    /** 修改密码。 */
    @Override
    public void changePassword(Long id, String oldPassword, String newPassword, PasswordAbility passwordAbility) {
        Account account = getById(id);
        Integer expectedVersion = account.getVersion();
        try {
            AccountDomainService.verifyPassword(account, oldPassword, passwordAbility);
        } catch (BizException e) {
            if (e.getCode() == UserServiceErrorCode.LOGIN_FAILED.getCode()) {
                throw new BizException(UserServiceErrorCode.PASSWORD_ERROR);
            }
            throw e;
        }
        AccountDomainService.changePassword(account, newPassword, passwordAbility);
        String passwordHash = account.getAccountInfo().getPassword().getHash();
        if (accountRepository.updatePassword(id, passwordHash, expectedVersion) == 0) {
            throw new BizException(UserServiceErrorCode.CONFLICT);
        }
    }

    /** 分页查询。 */
    @Override
    public PageResult<Account> page(int page, int size, String keyword, Integer status) {
        return accountRepository.page(page, size, keyword, status);
    }
}
