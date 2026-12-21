package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.client.domain.response.seller.CurrentSellerResponse;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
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
 * 当前卖家查询编排测试：Mock 取数门面，使用真实领域规则和 MapStruct 转换器。
 * 不启动 Spring、数据库或 HTTP，不能替代后续 Token 拦截器集成测试。
 */
@ExtendWith(MockitoExtension.class)
class CurrentSellerQueryTest {

    /** 模拟最新账号取数，不以 Token 中的角色和状态代替数据库结果。 */
    @Mock
    private AccountDomainFacade accountDomainFacade;

    /** 模拟按关联账号查询卖家，禁止按 userId 猜卖家编号。 */
    @Mock
    private SellerDomainFacade sellerDomainFacade;

    /** 真实被测查询组件及每个场景各自独立的数据。 */
    private SellerQueryFacadeImpl query;
    private Account account;
    private Seller seller;

    /** 构造 10 号账号、200 号卖家，并让 Token 的 userId 为另一个值。 */
    @BeforeEach
    void setUp() {
        UserContextHolder.clear();
        UserContextHolder.set(new UserContext(10L, 999L, "SELLER", "登录卖家"));
        query = new SellerQueryFacadeImpl(sellerDomainFacade, accountDomainFacade);

        account = new Account();
        account.setId(10L);
        account.getAccountInfo().setAccountId(10L);
        account.getAccountInfo().setRole(UserTypeEnum.SELLER);
        account.getAccountInfo().setStatus(UserStatusEnum.ENABLED);

        seller = new Seller();
        seller.setId(200L);
        seller.getSellerInfo().setSellerId(200L);
        seller.getSellerInfo().setName("测试卖家");
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        seller.getAccountInfo().setAccountId(10L);
    }

    /** 即使断言失败也清理线程上下文，避免测试之间串身份。 */
    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    /** 从 accountId 找到真实卖家，userId 与 sellerId 均不是查询账号的来源。 */
    @Test
    void returnsRealIdentityUsingLoginAccountIdRatherThanUserId() {
        // Arrange：真实账号与卖家主键不同，两个查询均按登录 accountId 打桩。
        stubEffectiveIdentity();

        // Act：经过真实领域规则和真实转换器。
        CurrentSellerResponse response = query.current();

        // Assert：先查账号，再按账号找档案；没有查详情、扫描分页或写操作。
        assertEquals(10L, response.getAccountId());
        assertEquals(200L, response.getSellerId());
        InOrder order = inOrder(accountDomainFacade, sellerDomainFacade);
        order.verify(accountDomainFacade).getById(10L);
        order.verify(sellerDomainFacade).getByAccountId(10L);
        verifyNoMoreInteractions(accountDomainFacade, sellerDomainFacade);
    }

    /** 无登录上下文时，本地调用也必须先拒绝，不能绕过身份来源限制。 */
    @Test
    void rejectsMissingLoginBeforeReadingData() {
        // Arrange：模拟尚未建立登录上下文。
        UserContextHolder.clear();

        // Act / Assert：明确 401，且不访问取数门面。
        assertRejected(UserServiceErrorCode.UNAUTHORIZED);
        verifyNoInteractions(accountDomainFacade, sellerDomainFacade);
    }

    /** 只有 userId 而没有 accountId，不能用兼容回退猜测账号。 */
    @Test
    void rejectsMissingLoginAccountIdWithoutFallingBackToUserId() {
        // Arrange：即使 userId 看起来像合法账号，也不是本用例的身份来源。
        UserContextHolder.set(new UserContext(null, 10L, "SELLER", "不完整登录态"));

        // Act / Assert：拒绝且不查库。
        assertRejected(UserServiceErrorCode.UNAUTHORIZED);
        verifyNoInteractions(accountDomainFacade, sellerDomainFacade);
    }

    /** Token 中仍写着 SELLER，实时角色已变为 BUYER 或缺失时也不能放行。 */
    @ParameterizedTest
    @NullSource
    @EnumSource(value = UserTypeEnum.class, names = "BUYER")
    void rejectsNonSellerRoleFromRealAccount(UserTypeEnum role) {
        // Arrange：只改变实时账号角色，保留原登录上下文。
        account.getAccountInfo().setRole(role);
        stubEffectiveIdentity();

        // Act / Assert：调用真实领域规则后统一拒绝。
        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 实时账号禁用或状态缺失时，旧登录快照不能继续证明有效。 */
    @ParameterizedTest
    @NullSource
    @EnumSource(value = UserStatusEnum.class, names = "DISABLED")
    void rejectsNonEnabledAccount(UserStatusEnum status) {
        // Arrange：Token 未变，只修改模拟的实时账号状态。
        account.getAccountInfo().setStatus(status);
        stubEffectiveIdentity();

        // Act / Assert：非明确启用均拒绝。
        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 账号启用也不能掩盖档案禁用或状态缺失，落实负责人选择的 A 规则。 */
    @ParameterizedTest
    @NullSource
    @EnumSource(value = UserStatusEnum.class, names = "DISABLED")
    void rejectsNonEnabledSeller(UserStatusEnum status) {
        // Arrange：保持真实账号有效，仅改变卖家状态。
        seller.getSellerInfo().setStatus(status);
        stubEffectiveIdentity();

        // Act / Assert：不以账号启用代替卖家启用。
        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 即使档案启用，只要关联其他账号也不能返回其身份。 */
    @Test
    void rejectsSellerBelongingToAnotherAccount() {
        // Arrange：返回一份启用但属于 99 号账号的档案。
        seller.getAccountInfo().setAccountId(99L);
        stubEffectiveIdentity();

        // Act / Assert：领域关联校验必须参与编排。
        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 两个聚合彼此一致但都不是登录账号时，也必须拒绝。 */
    @Test
    void rejectsConsistentIdentityThatDoesNotMatchLoginAccount() {
        // Arrange：取数异常地返回完整的 99 号账号及其卖家；内部关联本身并无矛盾。
        account.setId(99L);
        account.getAccountInfo().setAccountId(99L);
        seller.getAccountInfo().setAccountId(99L);
        stubEffectiveIdentity();

        // Act / Assert：还需与本次登录的 accountId=10 相符。
        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 账号确实不存在，只在本用例映射为非有效身份；无需继续查询卖家。 */
    @Test
    void mapsMissingAccountToForbidden() {
        // Arrange：复用账号领域门面已有的明确不存在错误码。
        when(accountDomainFacade.getById(10L))
                .thenThrow(new BizException(UserServiceErrorCode.ACCOUNT_NOT_FOUND));

        // Act / Assert：不泄露为详情查询语义，也不继续取卖家。
        assertRejected(UserServiceErrorCode.FORBIDDEN);
        verifyNoInteractions(sellerDomainFacade);
    }

    /** SELLER 账号没有关联档案时，不能拿账号编号凑出卖家身份。 */
    @Test
    void mapsMissingSellerToForbidden() {
        // Arrange：账号存在，按账号查卖家明确返回不存在。
        when(accountDomainFacade.getById(10L)).thenReturn(account);
        when(sellerDomainFacade.getByAccountId(10L))
                .thenThrow(new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));

        // Act / Assert：拒绝，不返回空身份或假身份。
        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 防御不符合 DomainFacade 契约的 null 账号结果，不能产生空指针或成功响应。 */
    @Test
    void rejectsUnexpectedNullAccountResult() {
        // Arrange：明确打桩为 null，模拟不完整的取数实现。
        when(accountDomainFacade.getById(10L)).thenReturn(null);
        when(sellerDomainFacade.getByAccountId(10L)).thenReturn(seller);

        // Act / Assert：交给领域规则统一拒绝。
        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 防御不符合 DomainFacade 契约的 null 卖家结果。 */
    @Test
    void rejectsUnexpectedNullSellerResult() {
        // Arrange：有效账号却没有可用档案对象。
        when(accountDomainFacade.getById(10L)).thenReturn(account);
        when(sellerDomainFacade.getByAccountId(10L)).thenReturn(null);

        // Act / Assert：不能把空结果当成功。
        assertRejected(UserServiceErrorCode.FORBIDDEN);
    }

    /** 仅映射明确的身份缺失码，其他账号业务异常必须原样传播。 */
    @ParameterizedTest
    @EnumSource(value = UserServiceErrorCode.class, names = {"INTERNAL_ERROR", "PARAM_ERROR", "NOT_FOUND"})
    void preservesOtherAccountBusinessErrors(UserServiceErrorCode errorCode) {
        // Arrange：通用 NOT_FOUND 也不是已约定的 ACCOUNT_NOT_FOUND，不能扩大吞错范围。
        BizException failure = new BizException(errorCode);
        when(accountDomainFacade.getById(10L)).thenThrow(failure);

        // Act / Assert：保留异常对象和业务码，不伪装成卖家无权限。
        assertSame(failure, assertThrows(BizException.class, () -> query.current()));
        verifyNoInteractions(sellerDomainFacade);
    }

    /** 卖家查询的其他业务异常也不能被宽泛地转成 403。 */
    @ParameterizedTest
    @EnumSource(value = UserServiceErrorCode.class, names = {"INTERNAL_ERROR", "PARAM_ERROR", "NOT_FOUND"})
    void preservesOtherSellerBusinessErrors(UserServiceErrorCode errorCode) {
        // Arrange：账号存在，卖家查询出现非明确身份缺失的异常。
        BizException failure = new BizException(errorCode);
        when(accountDomainFacade.getById(10L)).thenReturn(account);
        when(sellerDomainFacade.getByAccountId(10L)).thenThrow(failure);

        // Act / Assert：原样传播，后续异常处理层再按真实错误映射 HTTP。
        assertSame(failure, assertThrows(BizException.class, () -> query.current()));
    }

    /** 技术故障无论发生在哪个取数步骤，都不能转换成权限错误或降级成功。 */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void preservesTechnicalFailures(boolean failsAtSeller) {
        // Arrange：用普通运行时异常代表取数层的技术故障。
        IllegalStateException failure = new IllegalStateException("测试用取数失败");
        if (failsAtSeller) {
            when(accountDomainFacade.getById(10L)).thenReturn(account);
            when(sellerDomainFacade.getByAccountId(10L)).thenThrow(failure);
        } else {
            when(accountDomainFacade.getById(10L)).thenThrow(failure);
        }

        // Act / Assert：本用例不捕获所有异常，更不返回虚构身份。
        assertSame(failure, assertThrows(IllegalStateException.class, () -> query.current()));
    }

    /** 每次调用都重新查询，前一次成功不能在账号或档案禁用后继续复用。 */
    @Test
    void reloadsIdentityOnEveryCall() {
        // Arrange：同一个登录上下文，第一次账号与档案均启用。
        stubEffectiveIdentity();

        // Act：第一次成功；随后分别模拟账号禁用、档案禁用。
        assertEquals(200L, query.current().getSellerId());
        account.getAccountInfo().setStatus(UserStatusEnum.DISABLED);
        assertRejected(UserServiceErrorCode.FORBIDDEN);
        account.getAccountInfo().setStatus(UserStatusEnum.ENABLED);
        seller.getSellerInfo().setStatus(UserStatusEnum.DISABLED);
        assertRejected(UserServiceErrorCode.FORBIDDEN);

        // Assert：三次调用均实时取数，没有缓存上次身份；不代表已测试真实 HTTP Token。
        verify(accountDomainFacade, times(3)).getById(10L);
        verify(sellerDomainFacade, times(3)).getByAccountId(10L);
        verifyNoMoreInteractions(accountDomainFacade, sellerDomainFacade);
    }

    /** 原详情查询保留 SELLER_NOT_FOUND，不受 current 的局部错误映射影响。 */
    @Test
    void preservesLegacyDetailNotFoundSemantics() {
        // Arrange：原按卖家主键查详情的方法返回已有异常。
        BizException failure = new BizException(UserServiceErrorCode.SELLER_NOT_FOUND);
        when(sellerDomainFacade.getById(200L)).thenThrow(failure);

        // Act / Assert：同一个异常继续上抛，且不新增独立账号查询。
        assertSame(failure, assertThrows(BizException.class, () -> query.detail(200L)));
        verifyNoInteractions(accountDomainFacade);
    }

    /** 新增构造依赖后，原详情成功路径和响应字段仍保持不变。 */
    @Test
    void preservesLegacyDetailConversion() {
        // Arrange：原详情只调用卖家领域门面。
        when(sellerDomainFacade.getById(200L)).thenReturn(seller);

        // Act：使用原有详情转换方法。
        SellerResponse response = query.detail(200L);

        // Assert：原字段仍完整返回，不被替换成窄身份响应。
        assertEquals(200L, response.getSellerId());
        assertEquals(10L, response.getAccountId());
        assertEquals("测试卖家", response.getName());
        assertEquals(1, response.getStatus());
        verifyNoInteractions(accountDomainFacade);
    }

    /** 原分页仍按既有门面转换和返回分页信息，不混入当前卖家权限逻辑。 */
    @Test
    void preservesLegacyPageConversionAndMetadata() {
        // Arrange：原分页返回一条数据。
        when(sellerDomainFacade.page(2, 5, "测试", 1))
                .thenReturn(PageResult.of(List.of(seller), 6L, 2, 5));

        // Act：沿用原分页入口。
        PageResult<SellerResponse> result = query.page(2, 5, "测试", 1);

        // Assert：分页信息和原响应字段不变，未使用新的账号查询依赖。
        assertEquals(6L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(5, result.getSize());
        assertEquals(200L, result.getList().get(0).getSellerId());
        verifyNoInteractions(accountDomainFacade);
    }

    /** 每个需要完整取数的场景自行打桩，避免无登录等场景出现多余桩。 */
    private void stubEffectiveIdentity() {
        when(accountDomainFacade.getById(10L)).thenReturn(account);
        when(sellerDomainFacade.getByAccountId(10L)).thenReturn(seller);
    }

    /** 精确断言身份错误码，不把任何异常都算测试通过。 */
    private void assertRejected(UserServiceErrorCode errorCode) {
        BizException exception = assertThrows(BizException.class, () -> query.current());
        assertEquals(errorCode.getCode(), exception.getCode());
    }
}
