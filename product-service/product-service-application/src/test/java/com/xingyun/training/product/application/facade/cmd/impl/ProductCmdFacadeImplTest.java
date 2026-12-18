package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.ability.UserAbility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 商品写门面测试：卖家校验必须先于任何商品库访问。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductCmdFacadeImplTest {

    private final ProductDomainFacade productDomainFacade = mock(ProductDomainFacade.class);
    private final CategoryDomainFacade categoryDomainFacade = mock(CategoryDomainFacade.class);
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade = mock(AttributeTemplateDomainFacade.class);
    private final UserAbility userAbility = mock(UserAbility.class);
    private final PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);

    private final ProductCmdFacadeImpl facade = new ProductCmdFacadeImpl(
            productDomainFacade, categoryDomainFacade, attributeTemplateDomainFacade,
            userAbility, transactionManager);

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    @Test
    void rejectsDisabledSellerBeforeTouchingRepository() {
        // Arrange
        UserContext.set(loginUser("SELLER", 42L));
        when(userAbility.isSellerEnabled(42L)).thenReturn(false);

        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.create(request()));

        // Assert
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exception.getCode());
        verify(productDomainFacade, never()).create(any());
        verify(categoryDomainFacade, never()).getById(any());
        verify(attributeTemplateDomainFacade, never()).listByCategory(any());
    }

    @Test
    void rejectsNonSellerRoleWithoutCallingUserService() {
        // Arrange
        UserContext.set(loginUser("BUYER", 42L));

        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.create(request()));

        // Assert
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exception.getCode());
        verify(userAbility, never()).isSellerEnabled(any());
        verify(productDomainFacade, never()).create(any());
    }

    @Test
    void rejectsMissingLogin() {
        // Arrange
        UserContext.clear();

        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.create(request()));

        // Assert
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), exception.getCode());
        verify(productDomainFacade, never()).create(any());
    }

    private LoginUser loginUser(String role, Long accountId) {
        return new LoginUser(accountId, 1L, role, "tester");
    }

    private ProductCreateRequest request() {
        SkuRequest sku = new SkuRequest();
        sku.setSpec("白色 M 码");
        sku.setPrice(9900L);
        sku.setStock(10);
        ProductCreateRequest request = new ProductCreateRequest();
        request.setName("纯棉短袖T恤");
        request.setCategoryId(1L);
        request.setSkus(List.of(sku));
        return request;
    }
}
