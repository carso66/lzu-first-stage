package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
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

    /** 判断手机号是否已被账号占用。 */
    @Override
    public boolean existsByPhone(String phone) {
        return accountRepository.existsByPhone(phone);
    }

    /** 将请求提供的姓名、手机号同步至账号，未提供的字段保持原值。 */
    @Override
    public void updateProfile(Long id, String name, Phone phone) {
        accountRepository.update(id, account -> {
            if (name != null) {
                account.getAccountInfo().setName(name);
            }
            if (phone != null) {
                account.getAccountInfo().setPhone(phone);
            }
        });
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
        getById(id);
        accountRepository.updateStatus(id, status);
    }

    /** 修改密码。 */
    @Override
    public void changePassword(Long id, String oldPassword, String newPassword, PasswordAbility passwordAbility) {
        Account account = getById(id);
        // 原密码错误时返回明确的 PASSWORD_ERROR，而不是登录失败
        try {
            AccountDomainService.verifyPassword(account, oldPassword, passwordAbility);
        } catch (BizException e) {
            throw new BizException(UserServiceErrorCode.PASSWORD_ERROR);
        }
        AccountDomainService.changePassword(account, newPassword, passwordAbility);
        accountRepository.updatePassword(account.getId(), account.getAccountInfo().getPassword().getHash());
    }

    /** 分页查询。 */
    @Override
    public PageResult<Account> page(int page, int size, String keyword, Integer status) {
        return accountRepository.page(page, size, keyword, status);
    }
}
