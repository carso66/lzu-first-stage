package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.ability.AbilityConstants;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Password;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：AccountDomainServiceTest，按 given/when/then 组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class AccountDomainServiceTest {

    /** 测试用密码能力实现 */
    private final PasswordAbility passwordAbility = new PasswordAbility() {
        @Override
        public String provider() {
            return AbilityConstants.BCRYPT;
        }

        @Override
        public String encode(String raw) {
            return "hash:" + raw;
        }

        @Override
        public boolean matches(String raw, String hash) {
            return ("hash:" + raw).equals(hash);
        }
    };

    /**
     * 构造一个启用状态的买家账号。
     */
    private Account account() {
        Account account = new Account();
        account.setId(1L);
        account.getAccountInfo().setAccount("buyer01");
        account.getAccountInfo().setPassword(Password.of(passwordAbility.encode("123456")));
        account.getAccountInfo().setStatus(UserStatusEnum.ENABLED);
        account.getAccountInfo().setRole(UserTypeEnum.BUYER);
        return account;
    }

    @Test
    void normalizeTrimsAccount() {
        // Arrange: setup
        String account = " buyer01 ";

        // Act: run
        String normalized = AccountDomainService.normalizeAccount(account);

        // Assert: verify（结果断言 + 交互验证）
        assertEquals("buyer01", normalized);
    }

    @Test
    void checkLoginSuccess() {
        // Arrange: setup
        Account account = account();

        // Act
        Executable login = () -> AccountDomainService.checkLogin(account, "123456", passwordAbility);

        // Assert
        assertDoesNotThrow(login);
    }

    @Test
    void checkLoginWrongPassword() {
        // Arrange: setup
        Account account = account();

        // Act: run
        BizException ex = assertThrows(BizException.class,
                () -> AccountDomainService.checkLogin(account, "bad", passwordAbility));

        // Assert: verify（结果断言 + 交互验证）
        assertEquals(UserServiceErrorCode.LOGIN_FAILED.getCode(), ex.getCode());
    }

    @Test
    void checkLoginDisabled() {
        // Arrange: setup
        Account account = account();
        account.getAccountInfo().setStatus(UserStatusEnum.DISABLED);

        // Act: run
        BizException ex = assertThrows(BizException.class,
                () -> AccountDomainService.checkLogin(account, "123456", passwordAbility));

        // Assert: verify（结果断言 + 交互验证）
        assertEquals(UserServiceErrorCode.ACCOUNT_DISABLED.getCode(), ex.getCode());
    }

    @Test
    void checkLoginRejectsMissingAccount() {
        // Arrange
        Account missingAccount = null;

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> AccountDomainService.checkLogin(missingAccount, "123456", passwordAbility));

        // Assert
        assertEquals(UserServiceErrorCode.LOGIN_FAILED.getCode(), ex.getCode());
    }

    @Test
    void normalizeRejectsNullAndBlankAccount() {
        // Arrange
        String nullAccount = null;
        String blankAccount = "   ";

        // Act
        BizException nullEx = assertThrows(BizException.class,
                () -> AccountDomainService.normalizeAccount(nullAccount));
        BizException blankEx = assertThrows(BizException.class,
                () -> AccountDomainService.normalizeAccount(blankAccount));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_EMPTY.getCode(), nullEx.getCode());
        assertEquals(UserServiceErrorCode.ACCOUNT_EMPTY.getCode(), blankEx.getCode());
    }

    @Test
    void assertEnabledRejectsDisabledAccount() {
        // Arrange
        Account account = account();
        account.getAccountInfo().setStatus(UserStatusEnum.DISABLED);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> AccountDomainService.assertEnabled(account));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_DISABLED.getCode(), ex.getCode());
    }

    @Test
    void assertEnabledRejectsAccountWithoutAccountInfo() {
        // Arrange
        Account account = new Account();
        account.setAccountInfo(null);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> AccountDomainService.assertEnabled(account));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_DISABLED.getCode(), ex.getCode());
    }

    @Test
    void assertEnabledAllowsEnabledAccount() {
        // Arrange
        Account account = account();

        // Act
        Executable check = () -> AccountDomainService.assertEnabled(account);

        // Assert
        assertDoesNotThrow(check);
    }

    @Test
    void verifyPasswordRejectsMissingPassword() {
        // Arrange
        Account account = account();
        account.getAccountInfo().setPassword(null);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> AccountDomainService.verifyPassword(account, "123456", passwordAbility));

        // Assert
        assertEquals(UserServiceErrorCode.LOGIN_FAILED.getCode(), ex.getCode());
    }

    @Test
    void verifyPasswordRejectsWrongPassword() {
        // Arrange
        Account account = account();

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> AccountDomainService.verifyPassword(account, "bad", passwordAbility));

        // Assert
        assertEquals(UserServiceErrorCode.LOGIN_FAILED.getCode(), ex.getCode());
    }

    @Test
    void verifyPasswordAllowsMatchingPassword() {
        // Arrange
        Account account = account();

        // Act
        Executable check = () -> AccountDomainService.verifyPassword(account, "123456", passwordAbility);

        // Assert
        assertDoesNotThrow(check);
    }

    @Test
    void changePasswordStoresEncodedHash() {
        // Arrange
        Account account = account();

        // Act
        AccountDomainService.changePassword(account, "654321", passwordAbility);

        // Assert
        assertEquals("hash:654321", account.getAccountInfo().getPassword().getHash());
        assertDoesNotThrow(() -> AccountDomainService.verifyPassword(account, "654321", passwordAbility));
    }
}
