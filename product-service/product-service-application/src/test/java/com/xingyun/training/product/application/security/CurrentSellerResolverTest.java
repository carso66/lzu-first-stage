package com.xingyun.training.product.application.security;

import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.ability.AbilityConstants;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * 当前有效卖家解析：真实 Provider/角色检查 + Mock 领域能力，不冒充远程联调。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@ExtendWith(MockitoExtension.class)
class CurrentSellerResolverTest {
    @Mock
    private UserAbility ability;
    private CurrentSellerResolver resolver;

    @BeforeEach
    void setUp() {
        UserContext.clear();
        when(ability.provider()).thenReturn(AbilityConstants.FEIGN);
        resolver = new CurrentSellerResolver(new LoginAccessChecker(), new UserAbilityProvider(List.of(ability)));
        // 构造期 provider 选择已经验证，此后只观察用例调用，不把它混入请求交互次数。
        clearInvocations(ability);
    }

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    /** 三个编号刻意不同，必须取 accountId 查人并返回真实 sellerId。 */
    @Test
    void resolvesByAccountInsteadOfUserIdAndDoesNotCacheIdentity() {
        // Arrange
        UserContext.set(new LoginUser(10L, 999L, "SELLER", "卖家"));
        SellerIdentity first = SellerIdentity.of(10L, 200L);
        when(ability.currentSeller(10L)).thenReturn(first);
        // Act
        assertSame(first, resolver.requireEffectiveSeller());
        UserContext.set(new LoginUser(20L, 999L, "SELLER", "另一卖家"));
        when(ability.currentSeller(20L)).thenReturn(SellerIdentity.of(20L, 300L));
        SellerIdentity second = resolver.requireEffectiveSeller();
        // Assert
        assertEquals(300L, second.getSellerId());
        verify(ability).currentSeller(10L);
        verify(ability).currentSeller(20L);
        verifyNoMoreInteractions(ability);
    }

    /** 没有登录上下文时不查用户服务。 */
    @Test
    void rejectsMissingLoginWithoutCallingAbility() {
        // Arrange / Act
        BizException error = assertThrows(BizException.class, resolver::requireEffectiveSeller);
        // Assert
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), error.getCode());
        verifyNoInteractions(ability);
    }

    /** 缺失或未知角色都不能通过，不能仅因存在一个编号就视为卖家。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"BUYER", "ADMIN", "", "seller"})
    void rejectsNonSellerWithoutCallingAbility(String role) {
        // Arrange
        UserContext.set(new LoginUser(10L, 999L, role, "用户"));
        // Act
        BizException error = assertThrows(BizException.class, resolver::requireEffectiveSeller);
        // Assert
        assertEquals(ErrorCode.FORBIDDEN.getCode(), error.getCode());
        verifyNoInteractions(ability);
    }

    /** 非法可信上下文也不能拿 userId 顶替 accountId。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void rejectsMissingAccountWithoutFallingBackToUserId(Long accountId) {
        // Arrange
        UserContext.set(new LoginUser(accountId, 999L, "SELLER", "卖家"));
        // Act
        BizException error = assertThrows(BizException.class, resolver::requireEffectiveSeller);
        // Assert
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), error.getCode());
        verifyNoInteractions(ability);
    }

    /** 正常身份拒绝及依赖故障原样传播，不重试、不降级。 */
    @ParameterizedTest
    @EnumSource(value = ErrorCode.class, names = {"UNAUTHORIZED", "FORBIDDEN", "USER_SERVICE_UNAVAILABLE"})
    void propagatesFailureWithoutRetry(ErrorCode code) {
        // Arrange
        UserContext.set(new LoginUser(10L, 999L, "SELLER", "卖家"));
        BizException failure = new BizException(code);
        when(ability.currentSeller(10L)).thenThrow(failure);
        // Act / Assert
        assertSame(failure, assertThrows(BizException.class, resolver::requireEffectiveSeller));
        verify(ability).currentSeller(10L);
        verifyNoMoreInteractions(ability);
    }

    /** 即使替换能力实现违约，空结果或其他账号的身份也不能放行。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void failsClosedForUnreliableIdentity(boolean missing) {
        // Arrange
        UserContext.set(new LoginUser(10L, 999L, "SELLER", "卖家"));
        when(ability.currentSeller(10L)).thenReturn(missing ? null : SellerIdentity.of(20L, 200L));
        // Act
        BizException error = assertThrows(BizException.class, resolver::requireEffectiveSeller);
        // Assert
        assertEquals(ErrorCode.USER_SERVICE_UNAVAILABLE.getCode(), error.getCode());
    }
}
