package com.xingyun.training.pay.application.ability;

import com.xingyun.training.pay.domain.ability.AbilityConstants;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/** Provider 选择逻辑单测，不证明跨服务商品解析或失败映射已实现。 */
class ProductAbilityProviderTest {

    /** 唯一真实实现存在时返回该实现；其它标识的实现不能替代它。 */
    @Test
    void selectsExactlyOneFeignImplementation() {
        ProductAbility feign = ability(AbilityConstants.FEIGN);
        ProductAbility other = ability("other");

        ProductAbilityProvider provider = new ProductAbilityProvider(List.of(other, feign));

        assertSame(feign, provider.getDefault());
        verify(feign).provider();
        verifyNoMoreInteractions(feign);
    }

    /** 未装配真实实现时立即失败，不能回退到默认成功的 Mock。 */
    @Test
    void rejectsMissingFeignImplementation() {
        assertThrows(IllegalStateException.class, () -> new ProductAbilityProvider(List.of()));
        assertThrows(IllegalStateException.class,
                () -> new ProductAbilityProvider(List.of(ability("mock"))));
    }

    /** 同名实现重复时不能依赖 Bean 顺序随机选择。 */
    @Test
    void rejectsDuplicateFeignImplementations() {
        ProductAbility first = ability(AbilityConstants.FEIGN);
        ProductAbility second = ability(AbilityConstants.FEIGN);

        assertThrows(IllegalStateException.class,
                () -> new ProductAbilityProvider(List.of(first, second)));
    }

    /** 构造只提供实现标识的测试替身。 */
    private ProductAbility ability(String name) {
        ProductAbility ability = mock(ProductAbility.class);
        when(ability.provider()).thenReturn(name);
        return ability;
    }
}
