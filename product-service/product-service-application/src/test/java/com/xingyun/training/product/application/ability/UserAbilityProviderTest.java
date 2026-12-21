package com.xingyun.training.product.application.ability;

import com.xingyun.training.product.domain.ability.AbilityConstants;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Provider 装配测试，不需要真实网络；不以此证明用户身份校验已完成。 */
class UserAbilityProviderTest {

    /** 唯一真实实现存在时返回该实现，不调用任何业务方法。 */
    @Test
    void selectsExactlyOneFeignImplementation() {
        // Arrange：一个无关实现不能替代默认真实实现。
        UserAbility feign = ability(AbilityConstants.FEIGN);
        UserAbility other = ability("other");
        // Act：选择默认能力。
        UserAbilityProvider provider = new UserAbilityProvider(List.of(other, feign));
        // Assert：返回确定的真实实现，没有调用远程校验。
        assertSame(feign, provider.getDefault());
        verify(feign, never()).currentSeller(any());
    }

    /** 未装配真实实现时立即失败，不能回退到默认成功的 Mock。 */
    @Test
    void rejectsMissingFeignImplementation() {
        // Arrange / Act / Assert：空实现列表意味着应用装配错误。
        assertThrows(IllegalStateException.class, () -> new UserAbilityProvider(List.of()));
        assertThrows(IllegalStateException.class, () -> new UserAbilityProvider(List.of(ability("mock"))));
    }

    /** 同名实现重复时不能依赖 Bean 顺序随机选择。 */
    @Test
    void rejectsDuplicateFeignImplementations() {
        // Arrange：两个实现都宣称自己是默认真实实现。
        UserAbility first = ability(AbilityConstants.FEIGN);
        UserAbility second = ability(AbilityConstants.FEIGN);
        // Act / Assert：在启动装配时拒绝，而不是等业务请求产生歧义。
        assertThrows(IllegalStateException.class, () -> new UserAbilityProvider(List.of(first, second)));
    }

    /** 构造只提供实现标识的测试替身。 */
    private UserAbility ability(String name) {
        UserAbility ability = mock(UserAbility.class);
        when(ability.provider()).thenReturn(name);
        return ability;
    }
}
