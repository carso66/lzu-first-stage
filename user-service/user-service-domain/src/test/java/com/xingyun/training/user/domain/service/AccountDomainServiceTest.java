package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.ability.AbilityConstants;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Password;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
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

    @Test
    void updateProfileChangesNameAndPhoneWithoutChangingLoginInformation() {
        // Arrange
        Account account = account();
        // Act
        AccountDomainService.updateProfile(account, "李四", "13900000001");
        // Assert
        assertEquals("李四", account.getAccountInfo().getName());
        assertEquals("13900000001", account.getAccountInfo().getPhone().getValue());
        assertEquals("buyer01", account.getAccountInfo().getAccount());
        assertEquals("hash:123456", account.getAccountInfo().getPassword().getHash());
        assertEquals(UserStatusEnum.ENABLED, account.getAccountInfo().getStatus());
        assertEquals(UserTypeEnum.BUYER, account.getAccountInfo().getRole());
    }

    @Test
    void updateProfilePreservesNullAndBlankFields() {
        // Arrange
        Account account = account();
        account.getAccountInfo().setName("张三");
        account.getAccountInfo().setPhone(Phone.of("13800000001"));
        // Act
        AccountDomainService.updateProfile(account, null, " ");
        AccountDomainService.updateProfile(account, " ", null);
        // Assert
        assertEquals("张三", account.getAccountInfo().getName());
        assertEquals("13800000001", account.getAccountInfo().getPhone().getValue());
    }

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
}
