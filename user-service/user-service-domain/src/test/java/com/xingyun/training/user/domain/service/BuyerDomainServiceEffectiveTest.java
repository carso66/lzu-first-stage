package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;


import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 买家有效身份领域规则测试：只验证纯领域判断，不启动 Spring 或数据库。
 * 这里使用“账号启用、买家启用、角色为 BUYER、关联一致”的基准对象，再逐项破坏条件。
 */
class BuyerDomainServiceEffectiveTest {

    /** 基准对象满足全部条件时应通过，且不修改账号或买家。 */
    @Test
    void acceptsEffectiveBuyer() {
        Account account = validAccount();
        Buyer buyer = validBuyer();

        assertDoesNotThrow(() -> BuyerDomainService.assertEffective(account, buyer));
        assertEquals(10L, account.getId());
        assertEquals(200L, buyer.getId());
    }

    /** 真实角色缺失或不是 BUYER 都拒绝，不能沿用旧登录 Token 的角色快照。 */
    @ParameterizedTest
    @NullSource
    @EnumSource(value = UserTypeEnum.class, names = "SELLER")
    void rejectsNonBuyerRole(UserTypeEnum role) {
        Account account = validAccount();
        account.getAccountInfo().setRole(role);

        assertRejected(account, validBuyer());
    }

    /** 账号必须明确为启用，null 和禁用都不能通过。 */
    @ParameterizedTest
    @NullSource
    @EnumSource(value = UserStatusEnum.class, names = "DISABLED")
    void rejectsNonEnabledAccount(UserStatusEnum status) {
        Account account = validAccount();
        account.getAccountInfo().setStatus(status);

        assertRejected(account, validBuyer());
    }

    /** 账号启用不能替代买家档案启用，null 和禁用均拒绝。 */
    @ParameterizedTest
    @NullSource
    @EnumSource(value = UserStatusEnum.class, names = "DISABLED")
    void rejectsNonEnabledBuyer(UserStatusEnum status) {
        Buyer buyer = validBuyer();
        buyer.getBuyerInfo().setStatus(status);

        assertRejected(validAccount(), buyer);
    }

    /** 缺少任一聚合或内部实体时统一拒绝，不能因损坏数据产生空指针。 */
    @Test
    void rejectsMissingStructures() {
        assertRejected(null, validBuyer());
        Account noAccountInfo = validAccount();
        noAccountInfo.setAccountInfo(null);
        assertRejected(noAccountInfo, validBuyer());
        assertRejected(validAccount(), null);
        Buyer noAccountInfoBuyer = validBuyer();
        noAccountInfoBuyer.setAccountInfo(null);
        assertRejected(validAccount(), noAccountInfoBuyer);
        Buyer noBuyerInfo = validBuyer();
        noBuyerInfo.setBuyerInfo(null);
        assertRejected(validAccount(), noBuyerInfo);
    }

    /** 账号主键、账号内部编号或买家主键不一致/缺失时，关联身份不可信。 */
    @ParameterizedTest
    @EnumSource(value = IdDefect.class)
    void rejectsBrokenIdentityLinks(IdDefect defect) {
        Account account = validAccount();
        Buyer buyer = validBuyer();
        defect.apply(account, buyer);

        assertRejected(account, buyer);
    }

    /** 构造一份自身一致的启用买家账号。 */
    private Account validAccount() {
        Account account = new Account();
        account.setId(10L);
        account.getAccountInfo().setAccountId(10L);
        account.getAccountInfo().setRole(UserTypeEnum.BUYER);
        account.getAccountInfo().setStatus(UserStatusEnum.ENABLED);
        return account;
    }

    /** 构造一份与 10 号账号关联的启用买家档案。 */
    private Buyer validBuyer() {
        Buyer buyer = new Buyer();
        buyer.setId(200L);
        buyer.getBuyerInfo().setBuyerId(200L);
        buyer.getBuyerInfo().setStatus(UserStatusEnum.ENABLED);
        buyer.getAccountInfo().setAccountId(10L);
        return buyer;
    }

    /** 断言具体抛出 FORBIDDEN，而不是其他异常。 */
    private void assertRejected(Account account, Buyer buyer) {
        BizException exception = assertThrows(BizException.class,
                () -> BuyerDomainService.assertEffective(account, buyer));
        assertEquals(UserServiceErrorCode.FORBIDDEN.getCode(), exception.getCode());
    }

    /** 测试用编号损坏的各种情形；每个枚举值只破坏一个连接条件。 */
    private enum IdDefect {
        ACCOUNT_ID_NULL((account, buyer) -> account.setId(null)),
        ACCOUNT_INFO_ID_NULL((account, buyer) -> account.getAccountInfo().setAccountId(null)),
        ACCOUNT_INFO_ID_MISMATCH((account, buyer) -> account.getAccountInfo().setAccountId(11L)),
        BUYER_ID_NULL((account, buyer) -> buyer.setId(null)),
        BUYER_INFO_ID_NULL((account, buyer) -> buyer.getBuyerInfo().setBuyerId(null)),
        BUYER_INFO_ID_MISMATCH((account, buyer) -> buyer.getBuyerInfo().setBuyerId(201L)),
        BUYER_ACCOUNT_ID_NULL((account, buyer) -> buyer.getAccountInfo().setAccountId(null)),
        BUYER_BELONGS_TO_ANOTHER_ACCOUNT((account, buyer) -> buyer.getAccountInfo().setAccountId(11L));

        private final java.util.function.BiConsumer<Account, Buyer> mutation;

        IdDefect(java.util.function.BiConsumer<Account, Buyer> mutation) {
            this.mutation = mutation;
        }

        void apply(Account account, Buyer buyer) {
            mutation.accept(account, buyer);
        }
    }
}
