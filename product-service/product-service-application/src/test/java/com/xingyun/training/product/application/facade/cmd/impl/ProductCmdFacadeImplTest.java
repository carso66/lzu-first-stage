package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.enums.category.CommonStatus;
import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 单元测试：ProductCmdFacadeImpl（发布/上架/下架），按 AAA 组织。
 */
class ProductCmdFacadeImplTest {

    private final ProductDomainFacade productDomainFacade = mock(ProductDomainFacade.class);
    private final CategoryDomainFacade categoryDomainFacade = mock(CategoryDomainFacade.class);
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade = mock(AttributeTemplateDomainFacade.class);
    private final UserAbility userAbility = mock(UserAbility.class);

    private final ProductCmdFacadeImpl facade = new ProductCmdFacadeImpl(
            productDomainFacade, categoryDomainFacade, attributeTemplateDomainFacade, userAbility);

    @BeforeEach
    void setUp() {
        UserContext.set(new LoginUser(1L, 100L, "SELLER", "卖家"));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private ProductCreateRequest request() {
        ProductCreateRequest request = new ProductCreateRequest();
        request.setName(" iPhone 15 ");
        request.setCategoryId(1L);
        request.setAttributes(new HashMap<>());
        SkuRequest sku = new SkuRequest();
        sku.setSpec("256G 黑");
        sku.setPrice(699900L);
        sku.setStock(10);
        request.setSkus(List.of(sku));
        return request;
    }

    private Category enabledCategory() {
        Category category = new Category();
        category.setId(1L);
        category.setStatus(CommonStatus.ENABLED);
        return category;
    }

    private Product savedProduct() {
        Sku sku = new Sku();
        sku.setId(200L);
        sku.setProductId(100L);
        sku.setSpec("256G 黑");
        sku.setPrice(699900L);
        sku.setStock(10);
        sku.setStatus(1);
        Product product = new Product();
        product.setId(100L);
        product.setName("iPhone 15");
        product.setCategoryId(1L);
        product.setStatus(ProductStatus.DRAFT);
        product.setAttributes(new HashMap<>());
        product.setSkus(List.of(sku));
        return product;
    }

    @Test
    void publishShouldVerifySellerThenCreateDraftProduct() {
        // Arrange
        when(categoryDomainFacade.getById(1L)).thenReturn(enabledCategory());
        when(attributeTemplateDomainFacade.listByCategoryId(1L)).thenReturn(List.of());
        when(productDomainFacade.create(any(Product.class))).thenReturn(savedProduct());

        // Act
        ProductResponse response = facade.publish(request());

        // Assert
        assertEquals(100L, response.getId());
        assertEquals("iPhone 15", response.getName());
        assertEquals("DRAFT", response.getStatus());
        assertEquals(1, response.getSkus().size());
        assertEquals("256G 黑", response.getSkus().get(0).getSpec());
        verify(userAbility).verifySellerEnabled();
        verify(productDomainFacade).create(any(Product.class));
    }

    @Test
    void publishShouldThrowForbiddenWhenSellerDisabled() {
        // Arrange
        doThrow(new BizException(ProductServiceErrorCode.FORBIDDEN)).when(userAbility).verifySellerEnabled();

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.publish(request()));

        // Assert
        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(categoryDomainFacade, attributeTemplateDomainFacade, productDomainFacade);
    }

    @Test
    void publishShouldThrowWhenCategoryNotFound() {
        // Arrange
        when(categoryDomainFacade.getById(1L))
                .thenThrow(new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND));

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.publish(request()));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void publishShouldThrowWhenRequiredAttributeMissing() {
        // Arrange
        AttributeTemplate template = new AttributeTemplate();
        template.setName("brand");
        template.setRequired(true);
        when(categoryDomainFacade.getById(1L)).thenReturn(enabledCategory());
        when(attributeTemplateDomainFacade.listByCategoryId(1L)).thenReturn(List.of(template));

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.publish(request()));

        // Assert
        assertEquals(ProductServiceErrorCode.ATTRIBUTE_REQUIRED.getCode(), ex.getCode());
    }

    @Test
    void onShelfShouldValidateThenUpdateStatus() {
        // Arrange
        Product product = savedProduct();
        when(productDomainFacade.getById(1L)).thenReturn(product);
        when(categoryDomainFacade.getById(1L)).thenReturn(enabledCategory());
        when(attributeTemplateDomainFacade.listByCategoryId(1L)).thenReturn(List.of());

        // Act
        facade.onShelf(1L);

        // Assert
        verify(productDomainFacade).updateStatus(1L, ProductStatus.ON);
    }

    @Test
    void offShelfShouldDelegateUpdateStatus() {
        // Act
        facade.offShelf(1L);

        // Assert
        verify(productDomainFacade).updateStatus(1L, ProductStatus.OFF);
    }

    @Test
    void onShelfShouldThrowForbiddenWhenRoleIsBuyer() {
        // Arrange
        UserContext.set(new LoginUser(1L, 200L, "BUYER", "买家"));

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.onShelf(1L));

        // Assert
        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(productDomainFacade, categoryDomainFacade, attributeTemplateDomainFacade);
    }

    @Test
    void offShelfShouldThrowForbiddenWhenRoleIsBuyer() {
        // Arrange
        UserContext.set(new LoginUser(1L, 200L, "BUYER", "买家"));

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.offShelf(1L));

        // Assert
        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(productDomainFacade);
    }
}
