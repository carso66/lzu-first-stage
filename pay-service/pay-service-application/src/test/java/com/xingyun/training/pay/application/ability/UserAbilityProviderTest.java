package com.xingyun.training.pay.application.ability;

import com.xingyun.training.pay.domain.ability.AbilityConstants;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Provider 选择逻辑单测，不证明跨服务身份解析或失败映射已实现。 */
class UserAbilityProviderTest {

    /** 唯一真实实现存在时返回该实现；其它标识的实现不能替代它。 */
    @Test
    void selectsExactlyOneFeignImplementation() {
        UserAbility feign = ability(AbilityConstants.FEIGN);
        UserAbility other = ability("other");

        UserAbilityProvider provider = new UserAbilityProvider(List.of(other, feign));

        assertSame(feign, provider.getDefault());
        verify(feign, never()).currentBuyer();
    }

    /** 未装配真实实现时立即失败，不能回退到默认成功的 Mock。 */
    @Test
    void rejectsMissingFeignImplementation() {
        assertThrows(IllegalStateException.class, () -> new UserAbilityProvider(List.of()));
        assertThrows(IllegalStateException.class,
                () -> new UserAbilityProvider(List.of(ability("mock"))));
    }

    /** 同名实现重复时不能依赖 Bean 顺序随机选择。 */
    @Test
    void rejectsDuplicateFeignImplementations() {
        UserAbility first = ability(AbilityConstants.FEIGN);
        UserAbility second = ability(AbilityConstants.FEIGN);

        assertThrows(IllegalStateException.class,
                () -> new UserAbilityProvider(List.of(first, second)));
    }

    /** 构造只提供实现标识的测试替身。 */
    private UserAbility ability(String name) {
        UserAbility ability = mock(UserAbility.class);
        when(ability.provider()).thenReturn(name);
        return ability;
    }
}
