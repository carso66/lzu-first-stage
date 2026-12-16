package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.ProductIdRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.enums.category.CommonStatusEnum;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.enums.user.UserTypeEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.SellerInfo;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：ProductCmdFacadeImplTest，重点验证「卖家校验失败时不得落库」的副作用阻断；
 * <p> 卖家身份 id 取自 LoginUser.identityId（Token 上下文），测试里用 UserContext 显式设置。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductCmdFacadeImplTest {

    private static final long SELLER_ID = 1L;
    private static final long ACCOUNT_ID = 9L;
    private static final long CATEGORY_ID = 2L;
    private static final long PRODUCT_ID = 5L;
    private static final long SKU_ID = 50L;
    private static final long COLOR_ID = 7L;
    private static final String COLOR = "颜色";

    private final ProductDomainFacade productDomainFacade = mock(ProductDomainFacade.class);
    private final CategoryDomainFacade categoryDomainFacade = mock(CategoryDomainFacade.class);
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade =
            mock(AttributeTemplateDomainFacade.class);
    private final UserAbility userAbility = mock(UserAbility.class);
    private final ProductCmdFacadeImpl facade = new ProductCmdFacadeImpl(
            productDomainFacade, categoryDomainFacade, attributeTemplateDomainFacade, userAbility);

    @BeforeEach
    void setUpLoginContext() {
        UserContext.set(new LoginUser(ACCOUNT_ID, SELLER_ID, UserTypeEnum.SELLER, "演示卖家"));
    }

    @AfterEach
    void clearLoginContext() {
        UserContext.clear();
    }

    private static ProductCreateRequest createRequest(Map<String, String> attributes, long price, int stock) {
        SkuRequest sku = new SkuRequest();
        sku.setSpec("颜色:白");
        sku.setPrice(price);
        sku.setStock(stock);
        ProductCreateRequest request = new ProductCreateRequest();
        request.setName("连衣裙");
        request.setCategoryId(CATEGORY_ID);
        request.setAttributes(attributes);
        request.setSkus(List.of(sku));
        return request;
    }

    private static Category category(boolean withRequiredAttribute) {
        Category category = new Category();
        category.setId(CATEGORY_ID);
        category.setLevel(1);
        category.setStatus(CommonStatusEnum.ENABLED.getCode());
        if (withRequiredAttribute) {
            CategoryAttribute relation = new CategoryAttribute();
            relation.setAttributeId(COLOR_ID);
            relation.setRequired(Boolean.TRUE);
            category.getAttributes().add(relation);
        }
        return category;
    }

    private static AttributeTemplate template(long id, String name) {
        AttributeTemplate template = new AttributeTemplate();
        template.setId(id);
        template.setName(name);
        return template;
    }

    private static Sku sku(int status, int stock) {
        Sku sku = new Sku();
        sku.setPrice(new Price(9900L));
        sku.setStock(new Stock(stock));
        sku.setStatus(status);
        return sku;
    }

    private static Product product(long id, Sku... skus) {
        Product product = new Product();
        product.setId(id);
        product.setName("连衣裙");
        product.setCategoryId(CATEGORY_ID);
        product.setStatus(ProductStatusEnum.DRAFT.getCode());
        product.setSkus(List.of(skus));
        return product;
    }

    private static SellerInfo sellerInfo() {
        SellerInfo sellerInfo = new SellerInfo();
        sellerInfo.setSellerId(SELLER_ID);
        sellerInfo.setStatus(CommonStatusEnum.ENABLED.getCode());
        return sellerInfo;
    }

    private static ProductIdRequest idRequest(long id) {
        ProductIdRequest request = new ProductIdRequest();
        request.setId(id);
        return request;
    }

    @Test
    void createShouldVerifySellerWithLoginIdentityId() {
        // Arrange
        when(userAbility.verifySellerEnabled(SELLER_ID)).thenReturn(sellerInfo());
        when(categoryDomainFacade.getById(CATEGORY_ID, true)).thenReturn(category(false));
        when(productDomainFacade.create(any(Product.class))).thenReturn(product(PRODUCT_ID, sku(1, 3)));

        // Act
        facade.create(createRequest(Map.of(), 9900L, 3));

        // Assert
        verify(userAbility).verifySellerEnabled(SELLER_ID);
        verify(productDomainFacade).create(any(Product.class));
    }

    @Test
    void createShouldRejectBuyerIdentity() {
        // Arrange：买家身份（即使账号/身份 id 存在）不得发布商品，且不触发任何下游调用
        UserContext.set(new LoginUser(ACCOUNT_ID, 99L, UserTypeEnum.BUYER, "演示买家"));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.create(createRequest(Map.of(), 9900L, 3)));

        // Assert
        assertEquals(ProductServiceErrorCode.SELLER_UNAVAILABLE.getCode(), ex.getCode());
        verifyNoInteractions(userAbility, categoryDomainFacade,
                attributeTemplateDomainFacade, productDomainFacade);
    }

    @Test
    void createShouldThrowUnauthorizedWhenIdentityIdMissing() {
        // Arrange：有登录上下文但缺少身份 id
        UserContext.set(new LoginUser(ACCOUNT_ID, null, UserTypeEnum.SELLER, "演示卖家"));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.create(createRequest(Map.of(), 9900L, 3)));

        // Assert
        assertEquals(ProductServiceErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(userAbility, categoryDomainFacade,
                attributeTemplateDomainFacade, productDomainFacade);
    }

    @Test
    void createShouldBlockSaveWhenSellerUnavailable() {
        // Arrange：卖家禁用 → 4301，且不得产生任何写副作用
        when(userAbility.verifySellerEnabled(SELLER_ID))
                .thenThrow(new BizException(ProductServiceErrorCode.SELLER_UNAVAILABLE));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.create(createRequest(Map.of(), 9900L, 3)));

        // Assert
        assertEquals(ProductServiceErrorCode.SELLER_UNAVAILABLE.getCode(), ex.getCode());
        verify(productDomainFacade, never()).create(any(Product.class));
        verifyNoInteractions(categoryDomainFacade);
    }

    @Test
    void createShouldThrowUnauthorizedWithoutLoginContext() {
        // Arrange：没有登录上下文（未过 Token 拦截器）
        UserContext.clear();

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.create(createRequest(Map.of(), 9900L, 3)));

        // Assert
        assertEquals(ProductServiceErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(userAbility);
        verify(productDomainFacade, never()).create(any(Product.class));
        verifyNoInteractions(categoryDomainFacade);
    }

    @Test
    void createShouldRejectMissingRequiredAttribute() {
        // Arrange：类目要求「颜色」必填，但请求没有该属性
        when(userAbility.verifySellerEnabled(SELLER_ID)).thenReturn(sellerInfo());
        when(categoryDomainFacade.getById(CATEGORY_ID, true)).thenReturn(category(true));
        when(attributeTemplateDomainFacade.findByIds(List.of(COLOR_ID)))
                .thenReturn(List.of(template(COLOR_ID, COLOR)));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.create(createRequest(Map.of(), 9900L, 3)));

        // Assert
        assertEquals(ProductServiceErrorCode.ATTRIBUTE_REQUIRED.getCode(), ex.getCode());
        verify(productDomainFacade, never()).create(any(Product.class));
    }

    @Test
    void createShouldSaveDraftProductAndMapResponse() {
        // Arrange
        when(userAbility.verifySellerEnabled(SELLER_ID)).thenReturn(sellerInfo());
        when(categoryDomainFacade.getById(CATEGORY_ID, true)).thenReturn(category(false));
        when(productDomainFacade.create(any(Product.class))).thenReturn(product(PRODUCT_ID, sku(1, 3)));

        // Act
        ProductResponse response = facade.create(createRequest(Map.of(COLOR, "白"), 9900L, 3));

        // Assert
        assertEquals(PRODUCT_ID, response.getId());
        assertEquals(ProductStatusEnum.DRAFT.getCode(), response.getStatus());
        assertEquals(1, response.getSkus().size());
        assertEquals(9900L, response.getSkus().get(0).getPrice());
        assertEquals(3, response.getSkus().get(0).getStock());
    }

    @Test
    void onShelfShouldValidateThenSetOn() {
        // Arrange
        when(productDomainFacade.getById(PRODUCT_ID)).thenReturn(product(PRODUCT_ID, sku(1, 10)));
        when(categoryDomainFacade.getById(CATEGORY_ID, true)).thenReturn(category(false));

        // Act
        facade.onShelf(idRequest(PRODUCT_ID));

        // Assert
        verify(productDomainFacade).updateStatus(PRODUCT_ID, ProductStatusEnum.ON.getCode());
    }

    @Test
    void onShelfShouldRejectWhenNoAvailableSku() {
        // Arrange：唯一 SKU 已停售 → 4103，状态不得被改
        when(productDomainFacade.getById(PRODUCT_ID)).thenReturn(product(PRODUCT_ID, sku(0, 10)));
        when(categoryDomainFacade.getById(CATEGORY_ID, true)).thenReturn(category(false));

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.onShelf(idRequest(PRODUCT_ID)));

        // Assert
        assertEquals(ProductServiceErrorCode.PRODUCT_NO_AVAILABLE_SKU.getCode(), ex.getCode());
        verify(productDomainFacade, never()).updateStatus(any(), any());
    }

    @Test
    void offShelfShouldSetOff() {
        // Arrange
        when(productDomainFacade.getById(PRODUCT_ID)).thenReturn(product(PRODUCT_ID, sku(1, 10)));

        // Act
        facade.offShelf(idRequest(PRODUCT_ID));

        // Assert
        verify(productDomainFacade).updateStatus(PRODUCT_ID, ProductStatusEnum.OFF.getCode());
    }

    @Test
    void deductStockShouldDelegateAndReturnTrue() {
        // Arrange
        StockDeductRequest request = new StockDeductRequest();
        request.setSkuId(SKU_ID);
        request.setQuantity(3);

        // Act
        Boolean result = facade.deductStock(request);

        // Assert
        assertEquals(Boolean.TRUE, result);
        verify(productDomainFacade).deductStock(SKU_ID, 3);
    }

    @Test
    void writeMethodsShouldBeTransactional() throws NoSuchMethodException {
        assertTrue(ProductCmdFacadeImpl.class
                .getMethod("create", ProductCreateRequest.class).isAnnotationPresent(Transactional.class));
        assertTrue(ProductCmdFacadeImpl.class
                .getMethod("onShelf", ProductIdRequest.class).isAnnotationPresent(Transactional.class));
        assertTrue(ProductCmdFacadeImpl.class
                .getMethod("offShelf", ProductIdRequest.class).isAnnotationPresent(Transactional.class));
        assertTrue(ProductCmdFacadeImpl.class
                .getMethod("deductStock", StockDeductRequest.class).isAnnotationPresent(Transactional.class));
    }
}
