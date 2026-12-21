package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.security.CurrentSellerResolver;
import com.xingyun.training.product.application.security.LoginAccessChecker;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.ability.AbilityConstants;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * 上下架编排使用真实登录检查、身份组件及domain规则；只Mock远程能力与领域门面边界。
 * 不启动Spring，事务与数据库锁另由真实集成测试证明。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@ExtendWith(MockitoExtension.class)
class ProductShelfFlowTest {
    private static final SellerIdentity SELLER = SellerIdentity.of(10L, 200L);
    @Mock private CategoryDomainFacade categories;
    @Mock private AttributeTemplateDomainFacade templates;
    @Mock private ProductDomainFacade products;
    @Mock private UserAbility users;
    private ProductCmdFacadeImpl cmd;

    @BeforeEach
    void setUp() {
        UserContext.set(new LoginUser(10L, 999L, "SELLER", "卖家"));
        when(users.provider()).thenReturn(AbilityConstants.FEIGN);
        LoginAccessChecker access = new LoginAccessChecker();
        cmd = new ProductCmdFacadeImpl(categories, templates, products, access,
                new CurrentSellerResolver(access, new UserAbilityProvider(List.of(users))));
        clearInvocations(users);
    }

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    /** 正确顺序是实时身份→主表锁→先验本人→类目/直接模板→全部SKU→规则→必要时局部更新。 */
    @ParameterizedTest
    @EnumSource(ProductStatus.class)
    void onShelfLocksAfterRemoteAndRechecksEvenWhenAlreadyOn(ProductStatus initial) {
        Product product = prepareOn(initial);
        cmd.onShelf(100L);
        assertEquals(ProductStatus.ON, product.getStatus());
        InOrder order = inOrder(users, products, categories, templates);
        order.verify(users).currentSeller(10L);
        order.verify(products).getByIdForUpdate(100L);
        order.verify(categories).getById(30L);
        order.verify(templates).listByCategoryId(30L);
        order.verify(products).loadSkus(product);
        if (initial != ProductStatus.ON) {
            order.verify(products).updateStatus(100L, ProductStatus.ON);
        }
        order.verifyNoMoreInteractions();
    }

    /** 下架主表即可；原OFF仍重新请求有效卖家，但不访问其他数据也不更新。 */
    @ParameterizedTest
    @EnumSource(ProductStatus.class)
    void offShelfNeverLoadsSalePrerequisitesAndSkipsRepeatedUpdate(ProductStatus initial) {
        Product product = product(initial);
        product.setSkus(null);
        product.setAttributes(null);
        when(users.currentSeller(10L)).thenReturn(SELLER);
        when(products.getByIdForUpdate(100L)).thenReturn(product);
        cmd.offShelf(100L);
        assertEquals(ProductStatus.OFF, product.getStatus());
        InOrder order = inOrder(users, products);
        order.verify(users).currentSeller(10L);
        order.verify(products).getByIdForUpdate(100L);
        if (initial != ProductStatus.OFF) {
            order.verify(products).updateStatus(100L, ProductStatus.OFF);
        }
        order.verifyNoMoreInteractions();
        verifyNoInteractions(categories, templates);
    }

    /** 匿名/买家均先拒绝，不能因为目标编号非法而掩盖权限错误，也不查人或读库。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"BUYER", "UNKNOWN"})
    void rejectsMissingLoginAndNonSellerBeforeRemoteOrDatabase(String role) {
        UserContext.clear();
        if (role != null) {
            UserContext.set(new LoginUser(10L, 999L, role, "无权限"));
        }
        ErrorCode code = role == null ? ErrorCode.UNAUTHORIZED : ErrorCode.FORBIDDEN;
        assertCode(code, () -> cmd.onShelf(0L));
        assertCode(code, () -> cmd.offShelf(0L));
        verifyNoInteractions(users, products, categories, templates);
    }

    /** 已登录卖家传错编号，远程校验与商品读取都不应发生。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void rejectsInvalidIdBeforeRemote(Long id) {
        assertCode(ErrorCode.PARAM_ERROR, () -> cmd.onShelf(id));
        assertCode(ErrorCode.PARAM_ERROR, () -> cmd.offShelf(id));
        verifyNoInteractions(users, products, categories, templates);
    }

    /** 上游401/403/503均保留，绝不先锁商品，也不吞成成功。 */
    @ParameterizedTest
    @EnumSource(value = ErrorCode.class, names = {"UNAUTHORIZED", "FORBIDDEN", "USER_SERVICE_UNAVAILABLE"})
    void propagatesRemoteDenialBeforeLock(ErrorCode code) {
        BizException failure = new BizException(code);
        when(users.currentSeller(10L)).thenThrow(failure);
        assertSame(failure, assertThrows(BizException.class, () -> cmd.onShelf(100L)));
        assertSame(failure, assertThrows(BizException.class, () -> cmd.offShelf(100L)));
        verifyNoInteractions(products, categories, templates);
    }

    /** 别人商品先拒绝，不泄漏类目/模板/规格校验结果，账号编号碰巧相等也不能绕过。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rejectsOtherSellerBeforeReadingSaleData(boolean on) {
        Product product = product(ProductStatus.DRAFT);
        product.setSellerId(10L);
        when(users.currentSeller(10L)).thenReturn(SELLER);
        when(products.getByIdForUpdate(100L)).thenReturn(product);
        assertCode(ErrorCode.FORBIDDEN, () -> invoke(on, 100L));
        verify(products).getByIdForUpdate(100L);
        verifyNoMoreInteractions(products);
        verifyNoInteractions(categories, templates);
        assertEquals(ProductStatus.DRAFT, product.getStatus());
    }

    /** 锁读取失败或商品不存在，错误直接传播，不进入跨聚合读取。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void stopsWhenLockedProductCannotBeRead(boolean on) {
        when(users.currentSeller(10L)).thenReturn(SELLER);
        BizException failure = new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        when(products.getByIdForUpdate(100L)).thenThrow(failure);
        assertSame(failure, assertThrows(BizException.class, () -> invoke(on, 100L)));
        verifyNoInteractions(categories, templates);
        verify(products).getByIdForUpdate(100L);
        verifyNoMoreInteractions(products);
    }

    /** 旧ON不跳过业务规则；失败不会调用UPDATE，保持原状态和元数据。 */
    @ParameterizedTest
    @ValueSource(strings = {"disabled-category", "required-missing", "no-enabled-sku"})
    void rejectsInvalidRepeatedOnWithoutUpdating(String mode) {
        Product product = product(ProductStatus.ON);
        Category category = category();
        AttributeTemplate template = template();
        when(users.currentSeller(10L)).thenReturn(SELLER);
        when(products.getByIdForUpdate(100L)).thenReturn(product);
        when(categories.getById(30L)).thenReturn(category);
        when(templates.listByCategoryId(30L)).thenReturn(List.of(template));
        switch (mode) {
            case "disabled-category" -> category.setStatus(CommonStatus.DISABLED);
            case "required-missing" -> product.getAttributes().clear();
            case "no-enabled-sku" -> product.getSkus().getFirst().setStatus(CommonStatus.DISABLED);
            default -> throw new AssertionError(mode);
        }
        assertThrows(BizException.class, () -> cmd.onShelf(100L));
        verify(products, never()).updateStatus(any(), any());
        assertEquals(ProductStatus.ON, product.getStatus());
        assertEquals(2000L, product.getUpdatedAt());
    }

    /** 规格装配和状态写入异常不能被捕获成成功；数据库回滚由集成测试验证。 */
    @ParameterizedTest
    @ValueSource(strings = {"sku", "update-on", "update-off"})
    void propagatesAssemblyAndWriteFailures(String mode) {
        Product product;
        if (mode.equals("update-off")) {
            product = product(ProductStatus.ON);
            when(users.currentSeller(10L)).thenReturn(SELLER);
            when(products.getByIdForUpdate(100L)).thenReturn(product);
        } else {
            product = prepareOn(ProductStatus.DRAFT);
        }
        BizException failure = new BizException(ErrorCode.INTERNAL_ERROR);
        if (mode.equals("sku")) {
            doThrow(failure).when(products).loadSkus(product);
        } else {
            doThrow(failure).when(products).updateStatus(eq(100L), any());
        }
        assertSame(failure, assertThrows(BizException.class, () -> invoke(!mode.equals("update-off"), 100L)));
        if (mode.equals("sku")) {
            verify(products, never()).updateStatus(any(), any());
        }
    }

    private Product prepareOn(ProductStatus status) {
        Product product = product(status);
        when(users.currentSeller(10L)).thenReturn(SELLER);
        when(products.getByIdForUpdate(100L)).thenReturn(product);
        when(categories.getById(30L)).thenReturn(category());
        when(templates.listByCategoryId(30L)).thenReturn(List.of(template()));
        return product;
    }

    private void invoke(boolean on, Long id) {
        if (on) {
            cmd.onShelf(id);
        } else {
            cmd.offShelf(id);
        }
    }

    private Product product(ProductStatus status) {
        Product product = ProductDomainService.create("商品", category(), SELLER,
                new HashMap<>(Map.of("面料", "棉")),
                List.of(ProductDomainService.createSku(null, 0L, 0, 1)), List.of(template()));
        product.setId(100L);
        product.setStatus(status);
        product.setUpdatedAt(2000L);
        product.getSkus().getFirst().setId(1001L);
        product.getSkus().getFirst().setProductId(100L);
        return product;
    }

    private Category category() {
        Category category = CategoryDomainService.create("上衣", null, 0);
        category.setId(30L);
        return category;
    }

    private AttributeTemplate template() {
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(30L);
        template.setName("面料");
        template.setRequired(true);
        return template;
    }

    private void assertCode(ErrorCode code, Runnable action) {
        assertEquals(code.getCode(), assertThrows(BizException.class, action::run).getCode());
    }
}
