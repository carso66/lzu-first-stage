package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ProductCmdFacadeImplTest {
    @Test
    void verifiesTheRequestedSellerAgainstTheLoginAccountBeforeUsingTheRepositories() {
        UserAbilityProvider users = mock(UserAbilityProvider.class);
        CategoryDomainFacade categories = mock(CategoryDomainFacade.class);
        AttributeTemplateDomainFacade templates = mock(AttributeTemplateDomainFacade.class);
        ProductDomainFacade products = mock(ProductDomainFacade.class);
        SkuDomainFacade skus = mock(SkuDomainFacade.class);
        var facade = new ProductCmdFacadeImpl(users, categories, templates, products, skus);
        var request = new ProductCreateRequest();
        request.setSellerId(7L);
        doThrow(new BizException(ErrorCode.SERVICE_UNAVAILABLE)).when(users).verifySellerEnabled(7L, 42L);
        UserContext.set(new LoginUser(42L, 7L, "SELLER", "fixture"));

        try {
            assertThatThrownBy(() -> facade.publish(request)).isInstanceOfSatisfying(BizException.class,
                    failure -> assertThat(failure.getCode()).isEqualTo(ErrorCode.SERVICE_UNAVAILABLE.getCode()));
        } finally {
            UserContext.clear();
        }

        verify(users).verifySellerEnabled(7L, 42L);
        verifyNoInteractions(categories, templates, products, skus);
    }
}
