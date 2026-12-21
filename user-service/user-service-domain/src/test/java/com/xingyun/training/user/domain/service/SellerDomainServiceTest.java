package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 有效卖家领域规则测试：仅用内存对象，不启动 Spring、数据库或 Nacos。
 * 账号编号刻意为 10，卖家编号为 200，避免两者恰好相等掩盖身份关联错误。
 */
class SellerDomainServiceTest {

    /** 双方启用且账号关联一致即可通过，不要求账号与卖家主键相同。 */
    @Test
    void acceptsEffectiveSellerWithDifferentAccountAndSellerIds() {
        // Arrange：卖家只需要持有关联账号编号，账号状态以独立查询的账号聚合为准。
        Account account = enabledAccount();
        Seller seller = enabledSeller();

        // Act / Assert：10 号账号对应 200 号卖家是合法关联。
        assertDoesNotThrow(() -> SellerDomainService.assertEffective(account, seller));
        assertNull(seller.getAccountInfo().getRole());
        assertNull(seller.getAccountInfo().getStatus());
    }

    /** 两类主键恰好相同也可以合法，规则既不要求相等，也不要求不等。 */
    @Test
    void acceptsCoincidentallyEqualAccountAndSellerIds() {
        // Arrange：只修改卖家自己的两个编号，不改变关联账号。
        Account account = enabledAccount();
        Seller seller = enabledSeller();
        seller.setId(10L);
        seller.getSellerInfo().setSellerId(10L);

        // Act / Assert：各自内部身份一致且正确关联时通过。
        assertDoesNotThrow(() -> SellerDomainService.assertEffective(account, seller));
    }

    /** 账号已被删除或查询不存在时，统一拒绝经营操作。 */
    @Test
    void rejectsMissingAccount() {
        // Arrange：卖家档案仍存在，但实时账号不存在。
        Seller seller = enabledSeller();

        // Act / Assert：不能仅靠档案或旧 Token 证明账号有效。
        assertForbidden(null, seller);
    }

    /** SELLER 账号没有卖家档案时，不能猜测卖家编号。 */
    @Test
    void rejectsMissingSeller() {
        // Arrange：账号存在且启用，但没有对应档案。
        Account account = enabledAccount();

        // Act / Assert：不以账号主键代替卖家主键。
        assertForbidden(account, null);
    }

    /** 账号结构、实时角色或实时状态任一不合法，都必须精确返回 403。 */
    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidAccounts")
    void rejectsInvalidAccount(String scenario, Consumer<Account> invalidate) {
        // Arrange：每组重新创建对象，只破坏该场景对应的账号字段。
        Account account = enabledAccount();
        Seller seller = enabledSeller();
        invalidate.accept(account);

        // Act / Assert：未知状态也拒绝，不因为仅检查 DISABLED 而漏放 null。
        assertForbidden(account, seller);
    }

    /** 档案不完整、禁用或关联了其他账号时，必须拒绝。 */
    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidSellers")
    void rejectsInvalidSeller(String scenario, Consumer<Seller> invalidate) {
        // Arrange：每组重新创建对象，账号始终有效。
        Account account = enabledAccount();
        Seller seller = enabledSeller();
        invalidate.accept(seller);

        // Act / Assert：不能以启用状态掩盖档案缺失或账号关联错误。
        assertForbidden(account, seller);
    }

    /** 校验无论成功还是失败，都不负责写状态、时间或版本。 */
    @Test
    void doesNotMutateAggregatesOnSuccessOrFailure() {
        // Arrange：记录双方时间和版本，便于检查校验是否有隐藏写入。
        Account account = enabledAccount();
        account.setUpdatedAt(1000L);
        account.setVersion(2);
        Seller seller = enabledSeller();
        seller.setUpdatedAt(2000L);
        seller.setVersion(3);

        // Act：先校验成功，再模拟档案刚被禁用，重新校验必须失败。
        SellerDomainService.assertEffective(account, seller);
        seller.getSellerInfo().setStatus(UserStatusEnum.DISABLED);
        assertForbidden(account, seller);

        // Assert：校验没有恢复启用、重写身份、更新时间或增加版本。
        assertAll(
                () -> assertEquals(10L, account.getId()),
                () -> assertEquals(10L, account.getAccountInfo().getAccountId()),
                () -> assertEquals(UserTypeEnum.SELLER, account.getAccountInfo().getRole()),
                () -> assertEquals(UserStatusEnum.ENABLED, account.getAccountInfo().getStatus()),
                () -> assertEquals(1000L, account.getUpdatedAt()),
                () -> assertEquals(2, account.getVersion()),
                () -> assertEquals(200L, seller.getId()),
                () -> assertEquals(200L, seller.getSellerInfo().getSellerId()),
                () -> assertEquals(10L, seller.getAccountInfo().getAccountId()),
                () -> assertEquals(UserStatusEnum.DISABLED, seller.getSellerInfo().getStatus()),
                () -> assertEquals(2000L, seller.getUpdatedAt()),
                () -> assertEquals(3, seller.getVersion())
        );
    }

    /** 账号侧的独立失败场景；Consumer 仅用于修改各自测试数据。 */
    private static Stream<Arguments> invalidAccounts() {
        return Stream.of(
                Arguments.of("账号信息缺失", (Consumer<Account>) a -> a.setAccountInfo(null)),
                Arguments.of("账号主键缺失", (Consumer<Account>) a -> a.setId(null)),
                Arguments.of("账号实体编号缺失", (Consumer<Account>) a -> a.getAccountInfo().setAccountId(null)),
                Arguments.of("账号内部编号不一致", (Consumer<Account>) a -> a.getAccountInfo().setAccountId(99L)),
                Arguments.of("实时角色为买家", (Consumer<Account>) a -> a.getAccountInfo().setRole(UserTypeEnum.BUYER)),
                Arguments.of("实时角色缺失", (Consumer<Account>) a -> a.getAccountInfo().setRole(null)),
                Arguments.of("实时账号已禁用", (Consumer<Account>) a -> a.getAccountInfo().setStatus(UserStatusEnum.DISABLED)),
                Arguments.of("实时账号状态缺失", (Consumer<Account>) a -> a.getAccountInfo().setStatus(null))
        );
    }

    /** 卖家侧的独立失败场景，包含有效但属于其他账号的档案。 */
    private static Stream<Arguments> invalidSellers() {
        return Stream.of(
                Arguments.of("卖家信息缺失", (Consumer<Seller>) s -> s.setSellerInfo(null)),
                Arguments.of("卖家关联账号信息缺失", (Consumer<Seller>) s -> s.setAccountInfo(null)),
                Arguments.of("卖家主键缺失", (Consumer<Seller>) s -> s.setId(null)),
                Arguments.of("卖家实体编号缺失", (Consumer<Seller>) s -> s.getSellerInfo().setSellerId(null)),
                Arguments.of("卖家内部编号不一致", (Consumer<Seller>) s -> s.getSellerInfo().setSellerId(999L)),
                Arguments.of("卖家关联账号编号缺失", (Consumer<Seller>) s -> s.getAccountInfo().setAccountId(null)),
                Arguments.of("卖家属于其他账号", (Consumer<Seller>) s -> s.getAccountInfo().setAccountId(99L)),
                Arguments.of("实时卖家已禁用", (Consumer<Seller>) s -> s.getSellerInfo().setStatus(UserStatusEnum.DISABLED)),
                Arguments.of("实时卖家状态缺失", (Consumer<Seller>) s -> s.getSellerInfo().setStatus(null))
        );
    }

    /** 构造启用的真实账号；不涉及登录、密码校验或 Token 解析。 */
    private Account enabledAccount() {
        Account account = new Account();
        account.setId(10L);
        account.getAccountInfo().setAccountId(10L);
        account.getAccountInfo().setRole(UserTypeEnum.SELLER);
        account.getAccountInfo().setStatus(UserStatusEnum.ENABLED);
        return account;
    }

    /** 构造属于 10 号账号的 200 号卖家，不从账号编号推断卖家编号。 */
    private Seller enabledSeller() {
        Seller seller = new Seller();
        seller.setId(200L);
        seller.getAccountInfo().setAccountId(10L);
        seller.getSellerInfo().setSellerId(200L);
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        return seller;
    }

    /** 所有无效身份都精确断言 FORBIDDEN，不能只断言抛任意异常。 */
    private void assertForbidden(Account account, Seller seller) {
        BizException exception = assertThrows(BizException.class,
                () -> SellerDomainService.assertEffective(account, seller));
        assertEquals(UserServiceErrorCode.FORBIDDEN.getCode(), exception.getCode());
    }
}
