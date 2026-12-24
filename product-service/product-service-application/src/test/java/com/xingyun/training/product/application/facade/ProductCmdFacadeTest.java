package com.xingyun.training.product.application.facade;

import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.application.facade.cmd.impl.ProductCmdFacadeImpl;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.application.facade.domain.StockDeductionDomainFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductCmdFacadeTest {
    private final UserAbility users = mock(UserAbility.class);
    private final CategoryDomainFacade categories = mock(CategoryDomainFacade.class);
    private final AttributeTemplateDomainFacade templates = mock(AttributeTemplateDomainFacade.class);
    private final ProductDomainFacade products = mock(ProductDomainFacade.class);
    private final SkuDomainFacade skus = mock(SkuDomainFacade.class);
    private final StockDeductionDomainFacade deductions = mock(StockDeductionDomainFacade.class);
    private final ProductCmdFacadeImpl cmd = new ProductCmdFacadeImpl(
            new UserAbilityProvider(users), categories, templates, products, skus, deductions);

    @BeforeEach
    void login() {
        UserContext.set(new LoginUser(10L, 3L, "SELLER", "卖家"));
    }

    @AfterEach
    void clearLogin() {
        UserContext.clear();
    }

    @Test
    void shouldStopBeforeReadingOrWritingProductWhenSellerDisabled() {
        // Arrange
        doThrow(new BizException(ErrorCode.FORBIDDEN)).when(users).checkSellerEnabled(10L);
        // Act
        BizException error = assertThrows(BizException.class, () -> cmd.publish(new ProductCreateRequest()));
        // Assert
        assertEquals(403, error.getCode());
        verify(users).checkSellerEnabled(10L);
        verifyNoInteractions(categories, templates, products, skus);
    }

    @Test
    void shouldRefuseAnonymousAndBuyerBeforeRemoteCall() {
        // Arrange
        UserContext.clear();
        // Act
        BizException anonymous = assertThrows(BizException.class, () -> cmd.offShelf(1L));
        UserContext.set(new LoginUser(10L, 3L, "BUYER", "买家"));
        BizException buyer = assertThrows(BizException.class, () -> cmd.offShelf(1L));
        // Assert
        assertEquals(401, anonymous.getCode());
        assertEquals(403, buyer.getCode());
        verifyNoInteractions(users, products);
    }

    @Test
    void shouldNotPublishWhenRequiredAttributeIsMissing() {
        // Arrange
        Category category = new Category();
        category.setId(1L);
        category.setStatus(CommonStatus.ENABLED);
        when(categories.getById(1L)).thenReturn(category);
        AttributeTemplate color = new AttributeTemplate();
        color.setRequired(true);
        color.setName("颜色");
        when(templates.listByCategoryId(1L)).thenReturn(List.of(color));
        SkuRequest sku = new SkuRequest();
        sku.setPrice(9900L);
        sku.setStock(1);
        ProductCreateRequest request = new ProductCreateRequest();
        request.setCategoryId(1L);
        request.setName("T恤");
        request.setSkus(List.of(sku));
        // Act
        BizException error = assertThrows(BizException.class, () -> cmd.publish(request));
        // Assert
        assertEquals(4004, error.getCode());
        verifyNoInteractions(products);
    }

    @Test
    void shouldRecheckCategoryBeforePuttingOnShelf() {
        // Arrange
        Product product = new Product();
        product.setSellerId(3L);
        product.setCategoryId(2L);
        when(products.getById(1L)).thenReturn(product);
        Category category = new Category();
        category.setStatus(CommonStatus.DISABLED);
        when(categories.getById(2L)).thenReturn(category);
        // Act
        BizException error = assertThrows(BizException.class, () -> cmd.onShelf(1L));
        // Assert
        assertEquals(400, error.getCode());
        verify(products, never()).updateStatus(anyLong(), any());
    }

    @Test
    void shouldRejectUnknownOwnerAndAnotherSellersProduct() {
        // Arrange
        Product product = new Product();
        when(products.getById(1L)).thenReturn(product);
        // Act
        BizException missing = assertThrows(BizException.class, () -> cmd.offShelf(1L));
        product.setSellerId(10L); // 恰好等于当前账号 ID，但与卖家 ID 3 不同
        BizException other = assertThrows(BizException.class, () -> cmd.onShelf(1L));
        // Assert
        assertEquals(403, missing.getCode());
        assertEquals(403, other.getCode());
        verify(products, never()).updateStatus(anyLong(), any());
    }

    @Test
    void shouldReportMissingSkuBeforeAttemptingDeduction() {
        UserContext.set(new LoginUser(20L, 7L, "BUYER", "买家"));
        // Arrange
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(1);
        when(skus.getById(99L)).thenThrow(new BizException(ErrorCode.SKU_NOT_FOUND));
        // Act
        BizException error = assertThrows(BizException.class, () -> cmd.deductStock(99L, request));
        // Assert
        assertEquals(4201, error.getCode());
        verify(skus, never()).deductStock(anyLong(), anyInt());
        verifyNoInteractions(products);
    }

    @Test
    void shouldTranslateFailedConditionalUpdate() {
        UserContext.set(new LoginUser(20L, 7L, "BUYER", "买家"));
        // Arrange
        Sku sku = new Sku();
        sku.setProductId(5L);
        when(skus.getById(7L)).thenReturn(sku);
        when(products.isOnShelfForDeduction(5L)).thenReturn(true);
        when(skus.deductStock(7L, 1)).thenReturn(false);
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(1);
        // Act
        BizException error = assertThrows(BizException.class, () -> cmd.deductStock(7L, request));
        // Assert
        assertEquals(4202, error.getCode());
        verify(skus).deductStock(7L, 1);
    }

    @Test
    void shouldValidateQuantityBeforeReadingSku() {
        UserContext.set(new LoginUser(20L, 7L, "BUYER", "买家"));
        // Arrange
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(0);
        // Act
        BizException error = assertThrows(BizException.class, () -> cmd.deductStock(7L, request));
        // Assert
        assertEquals(400, error.getCode());
        verifyNoInteractions(skus, products);
    }

    @Test
    void shouldRejectUnauthenticatedOrNonBuyerBeforeAccessingInventory() {
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(1);
        UserContext.clear();
        assertEquals(401, assertThrows(BizException.class,
                () -> cmd.deductStock(7L, request)).getCode());
        UserContext.set(new LoginUser(10L, 3L, "SELLER", "卖家"));
        assertEquals(403, assertThrows(BizException.class,
                () -> cmd.deductStock(7L, request)).getCode());
        UserContext.set(new LoginUser(20L, null, "BUYER", "仅账号"));
        assertEquals(403, assertThrows(BizException.class,
                () -> cmd.deductStock(7L, request)).getCode());
        verifyNoInteractions(skus, products);
    }
}
