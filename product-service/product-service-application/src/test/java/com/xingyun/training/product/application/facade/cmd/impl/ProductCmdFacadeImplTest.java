package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.application.config.UserContextHolder;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.client.domain.request.product.ProductCreateRequest;
import com.xingyun.training.product.client.domain.request.product.SkuRequest;
import com.xingyun.training.product.client.domain.request.product.StockDeductRequest;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import com.xingyun.training.product.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 商品写操作门面单元测试：验证事务边界分离、卖家资格阻断及上下架/扣库存编排。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@ExtendWith(MockitoExtension.class)
class ProductCmdFacadeImplTest {

    @Mock
    private UserAbilityProvider userAbilityProvider;
    @Mock
    private UserAbility userAbility;
    @Mock
    private CategoryDomainFacade categoryDomainFacade;
    @Mock
    private AttributeTemplateDomainFacade attributeTemplateDomainFacade;
    @Mock
    private ProductDomainFacade productDomainFacade;

    private ProductWriteTxService txService;
    private ProductCmdFacadeImpl cmdFacade;

    @BeforeEach
    void setUp() {
        txService = new ProductWriteTxService(categoryDomainFacade, attributeTemplateDomainFacade, productDomainFacade);
        cmdFacade = new ProductCmdFacadeImpl(userAbilityProvider, txService, productDomainFacade);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    void separatesRemoteSellerCheckFromTransactionalWriteBean() throws NoSuchMethodException {
        // Arrange
        var cmdCreate = ProductCmdFacadeImpl.class.getMethod("createProduct", ProductCreateRequest.class);
        var cmdOn = ProductCmdFacadeImpl.class.getMethod("onShelf", Long.class);
        var cmdOff = ProductCmdFacadeImpl.class.getMethod("offShelf", Long.class);
        var cmdDeduct = ProductCmdFacadeImpl.class.getMethod("deductStock", Long.class, StockDeductRequest.class);

        var txCreate = ProductWriteTxService.class.getMethod("createProduct", ProductCreateRequest.class);
        var txOn = ProductWriteTxService.class.getMethod("onShelf", Long.class);
        var txOff = ProductWriteTxService.class.getMethod("offShelf", Long.class);

        // Act & Assert
        assertFalse(cmdCreate.isAnnotationPresent(Transactional.class));
        assertFalse(cmdOn.isAnnotationPresent(Transactional.class));
        assertFalse(cmdOff.isAnnotationPresent(Transactional.class));
        assertTrue(cmdDeduct.isAnnotationPresent(Transactional.class));
        assertTrue(txCreate.isAnnotationPresent(Transactional.class));
        assertTrue(txOn.isAnnotationPresent(Transactional.class));
        assertTrue(txOff.isAnnotationPresent(Transactional.class));
    }

    @Test
    void rejectsUnauthenticatedAndNonSellerWithoutCallingUserAbilityOrDomainFacades() {
        // Arrange
        ProductCreateRequest request = validCreateRequest();

        // Act
        BizException unauthEx = assertThrows(BizException.class, () -> cmdFacade.createProduct(request));

        UserContextHolder.set(new UserContext(10L, 10L, "BUYER", "买家"));
        BizException buyerCreateEx = assertThrows(BizException.class, () -> cmdFacade.createProduct(request));
        BizException buyerOnEx = assertThrows(BizException.class, () -> cmdFacade.onShelf(1L));
        BizException buyerOffEx = assertThrows(BizException.class, () -> cmdFacade.offShelf(1L));

        // Assert
        assertEquals(ProductServiceErrorCode.UNAUTHORIZED, unauthEx.getErrorCode());
        assertEquals(ProductServiceErrorCode.FORBIDDEN, buyerCreateEx.getErrorCode());
        assertEquals(ProductServiceErrorCode.FORBIDDEN, buyerOnEx.getErrorCode());
        assertEquals(ProductServiceErrorCode.FORBIDDEN, buyerOffEx.getErrorCode());
        verifyNoInteractions(userAbilityProvider, categoryDomainFacade, attributeTemplateDomainFacade, productDomainFacade);
    }

    @Test
    void rejectsDisabledSellerWithZeroDbWrites() {
        // Arrange
        UserContextHolder.set(new UserContext(100L, 200L, "SELLER", "卖家"));
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(userAbility.isSellerEnabled(100L)).thenReturn(false);

        // Act
        BizException createEx = assertThrows(BizException.class, () -> cmdFacade.createProduct(validCreateRequest()));
        BizException onEx = assertThrows(BizException.class, () -> cmdFacade.onShelf(1L));
        BizException offEx = assertThrows(BizException.class, () -> cmdFacade.offShelf(1L));

        // Assert
        assertEquals(ProductServiceErrorCode.FORBIDDEN, createEx.getErrorCode());
        assertEquals(ProductServiceErrorCode.FORBIDDEN, onEx.getErrorCode());
        assertEquals(ProductServiceErrorCode.FORBIDDEN, offEx.getErrorCode());
        verifyNoInteractions(categoryDomainFacade, attributeTemplateDomainFacade, productDomainFacade);
    }

    @Test
    void propagatesAuthErrorFromUserServiceWithZeroDbWrites() {
        // Arrange
        UserContextHolder.set(new UserContext(100L, 200L, "SELLER", "卖家"));
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(userAbility.isSellerEnabled(100L)).thenThrow(new BizException(ProductServiceErrorCode.UNAUTHORIZED));

        // Act
        BizException ex = assertThrows(BizException.class, () -> cmdFacade.createProduct(validCreateRequest()));

        // Assert
        assertEquals(ProductServiceErrorCode.UNAUTHORIZED, ex.getErrorCode());
        verifyNoInteractions(categoryDomainFacade, attributeTemplateDomainFacade, productDomainFacade);
    }

    @Test
    void createsDraftProductWhenSellerAndAttributesValid() {
        // Arrange
        UserContextHolder.set(new UserContext(100L, 200L, "SELLER", "卖家"));
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(userAbility.isSellerEnabled(100L)).thenReturn(true);

        Category category = enabledCategory(3L);
        when(categoryDomainFacade.getById(3L)).thenReturn(category);
        when(attributeTemplateDomainFacade.list(3L)).thenReturn(List.of(requiredTemplate("颜色")));
        when(productDomainFacade.create(any(Product.class))).thenAnswer(inv -> {
            Product arg = inv.getArgument(0);
            arg.setId(55L);
            arg.getSkus().get(0).setId(101L);
            arg.getSkus().get(0).setProductId(55L);
            return arg;
        });

        // Act
        ProductResponse response = cmdFacade.createProduct(validCreateRequest());

        // Assert
        assertEquals(55L, response.getId());
        assertEquals("DRAFT", response.getStatus());
        assertEquals(1, response.getSkus().size());
        assertEquals(101L, response.getSkus().get(0).getId());
        assertEquals(9900L, response.getSkus().get(0).getPrice());
        verify(productDomainFacade).create(any(Product.class));
    }

    @Test
    void rejectsPublishWhenRequiredAttributeMissingWithoutSaving() {
        // Arrange
        UserContextHolder.set(new UserContext(100L, 200L, "SELLER", "卖家"));
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(userAbility.isSellerEnabled(100L)).thenReturn(true);
        when(categoryDomainFacade.getById(3L)).thenReturn(enabledCategory(3L));
        when(attributeTemplateDomainFacade.list(3L)).thenReturn(List.of(requiredTemplate("颜色"), requiredTemplate("尺码")));

        // Act
        BizException ex = assertThrows(BizException.class, () -> cmdFacade.createProduct(validCreateRequest()));

        // Assert
        assertEquals(ProductServiceErrorCode.ATTRIBUTE_REQUIRED, ex.getErrorCode());
        verify(productDomainFacade, never()).create(any());
    }

    @Test
    void rejectsOnShelfWhenAllSkusDisabled() {
        // Arrange
        UserContextHolder.set(new UserContext(100L, 200L, "SELLER", "卖家"));
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(userAbility.isSellerEnabled(100L)).thenReturn(true);

        Sku disabledSku = new Sku();
        disabledSku.setId(1L);
        disabledSku.setPrice(Price.of(9900L));
        disabledSku.setStock(Stock.of(1));
        disabledSku.setStatus(CommonStatusEnum.DISABLED);

        Product product = new Product();
        product.setId(55L);
        product.setCategoryId(3L);
        product.setStatus(ProductStatusEnum.DRAFT);
        product.setAttributes(Map.of("颜色", "白色"));
        product.setSkus(List.of(disabledSku));

        when(productDomainFacade.getById(55L)).thenReturn(product);
        when(categoryDomainFacade.getById(3L)).thenReturn(enabledCategory(3L));
        when(attributeTemplateDomainFacade.list(3L)).thenReturn(List.of(requiredTemplate("颜色")));

        // Act
        BizException ex = assertThrows(BizException.class, () -> cmdFacade.onShelf(55L));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, ex.getErrorCode());
        verify(productDomainFacade, never()).updateStatus(any(), any());
    }

    @Test
    void executesOnShelfAndOffShelfWhenValid() {
        // Arrange
        UserContextHolder.set(new UserContext(100L, 200L, "SELLER", "卖家"));
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(userAbility.isSellerEnabled(100L)).thenReturn(true);

        Sku enabledSku = new Sku();
        enabledSku.setId(1L);
        enabledSku.setPrice(Price.of(9900L));
        enabledSku.setStock(Stock.of(0));
        enabledSku.setStatus(CommonStatusEnum.ENABLED);

        Product product = new Product();
        product.setId(55L);
        product.setCategoryId(3L);
        product.setStatus(ProductStatusEnum.DRAFT);
        product.setAttributes(Map.of("颜色", "白色"));
        product.setSkus(List.of(enabledSku));

        when(productDomainFacade.getById(55L)).thenReturn(product);
        when(categoryDomainFacade.getById(3L)).thenReturn(enabledCategory(3L));
        when(attributeTemplateDomainFacade.list(3L)).thenReturn(List.of(requiredTemplate("颜色")));

        // Act
        cmdFacade.onShelf(55L);
        cmdFacade.offShelf(55L);

        // Assert
        verify(productDomainFacade).updateStatus(55L, ProductStatusEnum.ON);
        verify(productDomainFacade).updateStatus(55L, ProductStatusEnum.OFF);
    }

    @Test
    void delegatesDeductStockAndReturnsTrue() {
        // Arrange
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(2);

        // Act
        boolean deducted = cmdFacade.deductStock(11L, request);

        // Assert
        assertTrue(deducted);
        verify(productDomainFacade).deductStock(11L, 2);
    }

    private ProductCreateRequest validCreateRequest() {
        SkuRequest sku = new SkuRequest();
        sku.setSpec("白色 M 码");
        sku.setPrice(9900L);
        sku.setStock(1);

        ProductCreateRequest request = new ProductCreateRequest();
        request.setName("纯棉短袖 T 恤");
        request.setCategoryId(3L);
        request.setAttributes(Map.of("颜色", "白色"));
        request.setSkus(List.of(sku));
        return request;
    }

    private Category enabledCategory(Long id) {
        Category category = new Category();
        category.setId(id);
        category.setStatus(CommonStatusEnum.ENABLED);
        return category;
    }

    private AttributeTemplate requiredTemplate(String name) {
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(3L);
        template.setName(name);
        template.setRequired(true);
        template.setSkuDimension(true);
        return template;
    }
}
