package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Password;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;

/**
 * <p> @description 账号领域服务：账号规范化、登录校验、密码修改（充血方法集中在这里）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public final class AccountDomainService {

    private AccountDomainService() {
    }

    /**
     * 修改账号资料：仅修改传入的非空白姓名、手机号，保留登录信息及状态。
     */
    public static void updateProfile(Account account, String name, String phone) {
        AccountInfo info = account.getAccountInfo();
        if (name != null && !name.isBlank()) {
            info.setName(name);
        }
        if (phone != null && !phone.isBlank()) {
            info.setPhone(Phone.of(phone));
        }
    }

    /**
     * 账号去空格；空账号直接拒绝。
     */
    public static String normalizeAccount(String account) {
        if (account == null || account.isBlank()) {
            throw new BizException(UserServiceErrorCode.ACCOUNT_EMPTY);
        }
        return account.trim();
    }

    /**
     * 启用账号校验。
     */
    public static void assertEnabled(Account account) {
        AccountInfo info = account.getAccountInfo();
        if (info == null || info.getStatus() == UserStatusEnum.DISABLED) {
            throw new BizException(UserServiceErrorCode.ACCOUNT_DISABLED);
        }
    }

    /**
     * 校验明文密码；不匹配时抛 LOGIN_FAILED。
     */
    public static void verifyPassword(Account account, String raw, PasswordAbility passwordAbility) {
        AccountInfo info = account.getAccountInfo();
        Password password = info == null ? null : info.getPassword();
        if (password == null || !password.matches(raw, passwordAbility)) {
            throw new BizException(UserServiceErrorCode.LOGIN_FAILED);
        }
    }

    /**
     * 修改密码：只保存 hash，不保存明文。
     */
    public static void changePassword(Account account, String raw, PasswordAbility passwordAbility) {
        account.getAccountInfo().setPassword(Password.of(passwordAbility.encode(raw)));
    }

    /**
     * 登录统一校验：账号存在、启用、密码正确。
     */
    public static void checkLogin(Account account, String rawPassword, PasswordAbility passwordAbility) {
        if (account == null) {
            throw new BizException(UserServiceErrorCode.LOGIN_FAILED);
        }
        assertEnabled(account);
        verifyPassword(account, rawPassword, passwordAbility);
    }
}
