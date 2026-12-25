package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * 当前买家查询编排测试：Mock 取数门面，使用真实买家领域规则和 MapStruct 转换器。
 * 不启动 Spring、数据库或 HTTP；真实 Token 拦截器的闭环另由 HTTP 集成测试验证。
 */
@ExtendWith(MockitoExtension.class)
class CurrentBuyerQueryTest {

    /** 模拟实时账号取数；不使用 Token 内的角色、状态快照。 */
    @Mock
    private AccountDomainFacade accountDomainFacade;

    /** 模拟按登录账号取买家档案；禁止把 userId 或 buyerId 当账号编号查库。 */
    @Mock
    private BuyerDomainFacade buyerDomainFacade;

    /** 真实被测查询组件以及每个场景各自独立的数据。 */
    private BuyerQueryFacadeImpl query;
    private Account account;
    private Buyer buyer;

    /** 构造 10 号账号、200 号买家，并让 Token 的 userId 刻意不同于账号编号。 */
    @BeforeEach
    void setUp() {
        UserContextHolder.clear();
        UserContextHolder.set(new UserContext(10L, 999L, "BUYER", "登录买家"));
        query = new BuyerQueryFacadeImpl(buyerDomainFacade, accountDomainFacade);

        account = new Account();
        account.setId(10L);
        account.getAccountInfo().setAccountId(10L);
        account.getAccountInfo().setRole(UserTypeEnum.BUYER);
        account.getAccountInfo().setStatus(UserStatusEnum.ENABLED);

        buyer = new Buyer();
        buyer.setId(200L);
        buyer.getBuyerInfo().setBuyerId(200L);
        buyer.getBuyerInfo().setName("测试买家");
        buyer.getBuyerInfo().setPhone("13800000001");
        buyer.getBuyerInfo().setStatus(UserStatusEnum.ENABLED);
        buyer.getBuyerInfo().setCooperationStatus(1);
        buyer.getAccountInfo().setAccountId(10L);
    }

    /** 即使断言失败也清理线程上下文，避免测试之间串身份。 */
    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    /** 从 accountId 找到真实买家，userId 与 buyerId 均不是查询账号的来源。 */
    @Test
    void returnsRealIdentityUsingLoginAccountId() {
        stubEffectiveIdentity();

        BuyerResponse response = query.current();

        assertEquals(10L, response.getAccountId());
        assertEquals(200L, response.getBuyerId());
        assertEquals("测试买家", response.getName());
        assertEquals(1, response.getStatus());
        InOrder order = inOrder(accountDomainFacade, buyerDomainFacade);
        order.verify(accountDomainFacade).getById(10L);
        order.verify(buyerDomainFacade).getByAccountId(10L);
        verifyNoMoreInteractions(accountDomainFacade, buyerDomainFacade);
    }

    /** 无登录上下文时，本地调用也必须先拒绝，不能绕过身份来源限制。 */
    @Test
    void rejectsMissingLoginBeforeReadingData() {
        UserContextHolder.clear();

        assertRejected(UserServiceErrorCode.UNAUTHORIZED);
        verifyNoInteractions(accountDomainFacade, buyerDomainFacade);
    }

    /** 只有 userId 而没有 accountId，不能用兼容回退猜测账号。 */
    @Test
    void rejectsMissingLoginAccountIdWithoutFallingBackToUserId() {
        UserContextHolder.set(new UserContext(null, 10L, "BUYER", "不完整登录态"));

        assertRejected(UserServiceErrorCode.UNAUTHORIZED);
        verifyNoInteractions(accountDomainFacade, buyerDomainFacade);
    }

    /** Token 中仍写着 BUYER，但实时角色已变为 SELLER 或缺失时也不能放行。 */
    @ParameterizedTest
    @NullSource
    @EnumSource(value = UserTypeEnum.class, names = "SELLER")
    void rejectsNonBuyerRoleFromRealAccount(UserTypeEnum role) {
        account.getAccountInfo().setRole(role);
        stubEffectiveIdentity();

        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 实时账号禁用或状态缺失时，旧登录快照不能继续证明有效。 */
    @ParameterizedTest
    @NullSource
    @EnumSource(value = UserStatusEnum.class, names = "DISABLED")
    void rejectsNonEnabledAccount(UserStatusEnum status) {
        account.getAccountInfo().setStatus(status);
        stubEffectiveIdentity();

        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 账号启用也不能掩盖买家档案禁用或状态缺失。 */
    @ParameterizedTest
    @NullSource
    @EnumSource(value = UserStatusEnum.class, names = "DISABLED")
    void rejectsNonEnabledBuyer(UserStatusEnum status) {
        buyer.getBuyerInfo().setStatus(status);
        stubEffectiveIdentity();

        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 即使档案启用，只要关联其他账号也不能返回其身份。 */
    @Test
    void rejectsBuyerBelongingToAnotherAccount() {
        buyer.getAccountInfo().setAccountId(99L);
        stubEffectiveIdentity();

        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 两个聚合彼此一致但都不是登录账号时，也必须拒绝。 */
    @Test
    void rejectsConsistentIdentityThatDoesNotMatchLoginAccount() {
        account.setId(99L);
        account.getAccountInfo().setAccountId(99L);
        buyer.getAccountInfo().setAccountId(99L);
        stubEffectiveIdentity();

        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 买家聚合主键和档案内部 buyerId 不一致，说明身份数据损坏，不能作为可信响应。 */
    @Test
    void rejectsInconsistentBuyerPrimaryKey() {
        buyer.getBuyerInfo().setBuyerId(201L);
        stubEffectiveIdentity();

        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 账号确实不存在时，只在本用例映射为非有效身份，无需继续查询买家。 */
    @Test
    void mapsMissingAccountToForbidden() {
        when(accountDomainFacade.getById(10L))
                .thenThrow(new BizException(UserServiceErrorCode.ACCOUNT_NOT_FOUND));

        assertRejected(UserServiceErrorCode.FORBIDDEN);
        verifyNoInteractions(buyerDomainFacade);
    }

    /** 账号没有关联买家档案时，不能拿账号编号凑出买家身份。 */
    @Test
    void mapsMissingBuyerToForbidden() {
        when(accountDomainFacade.getById(10L)).thenReturn(account);
        when(buyerDomainFacade.getByAccountId(10L))
                .thenThrow(new BizException(UserServiceErrorCode.BUYER_NOT_FOUND));

        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 不完整的取数结果（null 账号）要交领域规则统一拒绝，不能抛出空指针或成功。 */
    @Test
    void rejectsUnexpectedNullAccountResult() {
        when(accountDomainFacade.getById(10L)).thenReturn(null);
        when(buyerDomainFacade.getByAccountId(10L)).thenReturn(buyer);

        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 不完整的取数结果（null 买家）同样不能当成功。 */
    @Test
    void rejectsUnexpectedNullBuyerResult() {
        when(accountDomainFacade.getById(10L)).thenReturn(account);
        when(buyerDomainFacade.getByAccountId(10L)).thenReturn(null);

        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 只映射明确的身份缺失码，其他账号业务异常必须原样传播。 */
    @ParameterizedTest
    @EnumSource(value = UserServiceErrorCode.class, names = {"INTERNAL_ERROR", "PARAM_ERROR", "NOT_FOUND"})
    void preservesOtherAccountBusinessErrors(UserServiceErrorCode errorCode) {
        BizException failure = new BizException(errorCode);
        when(accountDomainFacade.getById(10L)).thenThrow(failure);

        assertSame(failure, assertThrows(BizException.class, () -> query.current()));
        verifyNoInteractions(buyerDomainFacade);
    }

    /** 买家查询的其他业务异常也不能被宽泛地转成 403。 */
    @ParameterizedTest
    @EnumSource(value = UserServiceErrorCode.class, names = {"INTERNAL_ERROR", "PARAM_ERROR", "NOT_FOUND"})
    void preservesOtherBuyerBusinessErrors(UserServiceErrorCode errorCode) {
        BizException failure = new BizException(errorCode);
        when(accountDomainFacade.getById(10L)).thenReturn(account);
        when(buyerDomainFacade.getByAccountId(10L)).thenThrow(failure);

        assertSame(failure, assertThrows(BizException.class, () -> query.current()));
    }

    /** 技术故障无论发生在哪个取数步骤，都不能转换成权限错误或降级成功。 */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void preservesTechnicalFailures(boolean failsAtBuyer) {
        IllegalStateException failure = new IllegalStateException("测试用取数失败");
        if (failsAtBuyer) {
            when(accountDomainFacade.getById(10L)).thenReturn(account);
            when(buyerDomainFacade.getByAccountId(10L)).thenThrow(failure);
        } else {
            when(accountDomainFacade.getById(10L)).thenThrow(failure);
        }

        assertSame(failure, assertThrows(IllegalStateException.class, () -> query.current()));
    }

    /** 每次调用都重新查询，前一次成功不能在账号或档案禁用后继续复用。 */
    @Test
    void reloadsIdentityOnEveryCall() {
        stubEffectiveIdentity();

        assertEquals(200L, query.current().getBuyerId());
        account.getAccountInfo().setStatus(UserStatusEnum.DISABLED);
        assertRejected(UserServiceErrorCode.FORBIDDEN);
        account.getAccountInfo().setStatus(UserStatusEnum.ENABLED);
        buyer.getBuyerInfo().setStatus(UserStatusEnum.DISABLED);
        assertRejected(UserServiceErrorCode.FORBIDDEN);

        verify(accountDomainFacade, times(3)).getById(10L);
        verify(buyerDomainFacade, times(3)).getByAccountId(10L);
        verifyNoMoreInteractions(accountDomainFacade, buyerDomainFacade);
    }

    /** 原详情查询保留 BUYER_NOT_FOUND，不受 current 的局部错误映射影响。 */
    @Test
    void preservesLegacyDetailNotFoundSemantics() {
        BizException failure = new BizException(UserServiceErrorCode.BUYER_NOT_FOUND);
        when(buyerDomainFacade.getById(200L)).thenThrow(failure);

        assertSame(failure, assertThrows(BizException.class, () -> query.detail(200L)));
        verifyNoInteractions(accountDomainFacade);
    }

    /** 新增构造依赖后，原详情成功路径和响应字段仍保持不变。 */
    @Test
    void preservesLegacyDetailConversion() {
        when(buyerDomainFacade.getById(200L)).thenReturn(buyer);

        BuyerResponse response = query.detail(200L);

        assertEquals(200L, response.getBuyerId());
        assertEquals(10L, response.getAccountId());
        assertEquals("测试买家", response.getName());
        assertEquals(1, response.getStatus());
        verifyNoInteractions(accountDomainFacade);
    }

    /** 原分页仍按既有门面转换和返回分页信息，不混入当前买家权限逻辑。 */
    @Test
    void preservesLegacyPageConversionAndMetadata() {
        when(buyerDomainFacade.page(2, 5, "测试", 1))
                .thenReturn(PageResult.of(List.of(buyer), 6L, 2, 5));

        PageResult<BuyerResponse> result = query.page(2, 5, "测试", 1);

        assertEquals(6L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(5, result.getSize());
        assertEquals(200L, result.getList().get(0).getBuyerId());
        verifyNoInteractions(accountDomainFacade);
    }

    /** 每个需要完整取数的场景自行打桩，避免无登录等场景出现多余桩。 */
    private void stubEffectiveIdentity() {
        when(accountDomainFacade.getById(10L)).thenReturn(account);
        when(buyerDomainFacade.getByAccountId(10L)).thenReturn(buyer);
    }

    /** 精确断言业务错误码，不把任何异常都算测试通过。 */
    private void assertRejected(UserServiceErrorCode errorCode) {
        BizException exception = assertThrows(BizException.class, () -> query.current());
        assertEquals(errorCode.getCode(), exception.getCode());
    }
}
