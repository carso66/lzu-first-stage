package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.security.CurrentSellerResolver;
import com.xingyun.training.product.application.security.LoginAccessChecker;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.response.ProductResponse;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * 真实 Cmd/领域规则/身份组件/转换器，只 Mock 领域能力和门面边界，验证顺序与失败阻断。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@ExtendWith(MockitoExtension.class)
class ProductCreateFlowTest {
    @Mock
    private CategoryDomainFacade categories;
    @Mock
    private AttributeTemplateDomainFacade templates;
    @Mock
    private ProductDomainFacade products;
    @Mock
    private UserAbility users;
    private ProductCmdFacadeImpl cmd;

    @BeforeEach
    void setUp() {
        UserContext.set(new LoginUser(10L, 999L, "SELLER", "卖家"));
        when(users.provider()).thenReturn(AbilityConstants.FEIGN);
        LoginAccessChecker login = new LoginAccessChecker();
        CurrentSellerResolver resolver = new CurrentSellerResolver(login, new UserAbilityProvider(List.of(users)));
        cmd = new ProductCmdFacadeImpl(categories, templates, products, login, resolver);
        clearInvocations(users);
    }

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    /** 有效卖家必须先于商品写入，直接模板只查一次，真实 sellerId 与账号/userId 均不同。 */
    @Test
    void createsDraftInCorrectOrderWithAllSkusAndRealSellerId() {
        // Arrange
        ProductCreateRequest request = request();
        allowSeller();
        allowCategoryAndTemplates(List.of());
        when(products.create(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            assertEquals("商品", product.getName());
            assertEquals(200L, product.getSellerId());
            assertEquals(ProductStatus.DRAFT, product.getStatus());
            assertNull(product.getId());
            assertEquals(2, product.getSkus().size());
            assertEquals(CommonStatus.ENABLED, product.getSkus().get(0).getStatus());
            assertEquals(CommonStatus.DISABLED, product.getSkus().get(1).getStatus());
            product.setId(70L);
            product.getSkus().get(0).setId(80L);
            product.getSkus().get(1).setId(81L);
            product.getSkus().forEach(sku -> sku.setProductId(70L));
            return product;
        });
        // Act
        ProductResponse response = cmd.create(request);
        // Assert
        assertEquals(70L, response.getId());
        assertEquals("DRAFT", response.getStatus());
        assertEquals(List.of(80L, 81L), response.getSkus().stream().map(sku -> sku.getId()).toList());
        assertEquals(0L, response.getSkus().get(0).getPrice());
        assertEquals(0, response.getSkus().get(0).getStock());
        assertEquals(" 商品 ", request.getName());
        assertNull(request.getSkus().get(0).getStatus());
        InOrder order = inOrder(users, categories, templates, products);
        order.verify(users).currentSeller(10L);
        order.verify(categories).getById(30L);
        order.verify(templates).listByCategoryId(30L);
        order.verify(products).create(any(Product.class));
        order.verifyNoMoreInteractions();
    }

    /** 本地调用不依赖 @Valid；基础输入错误不调用用户服务或任何领域门面。 */
    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    void rejectsInvalidInputBeforeRemoteOrDatabaseCalls(String scenario, ProductCreateRequest request) {
        // Arrange / Act
        BizException error = assertThrows(BizException.class, () -> cmd.create(request));
        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode(), scenario);
        verifyNoInteractions(users, categories, templates, products);
    }

    private static Stream<Arguments> invalidRequests() {
        List<Arguments> cases = new ArrayList<>();
        cases.add(Arguments.of("空请求", null));
        addInvalid(cases, "空名称", request -> request.setName(null));
        addInvalid(cases, "空串名称", request -> request.setName(""));
        addInvalid(cases, "空白名称", request -> request.setName("  "));
        addInvalid(cases, "超长名称", request -> request.setName("名".repeat(129)));
        addInvalid(cases, "空类目", request -> request.setCategoryId(null));
        addInvalid(cases, "零类目", request -> request.setCategoryId(0L));
        addInvalid(cases, "负类目", request -> request.setCategoryId(-1L));
        addInvalid(cases, "空规格集合", request -> request.setSkus(null));
        addInvalid(cases, "无规格", request -> request.setSkus(List.of()));
        addInvalid(cases, "null规格", request -> request.setSkus(Arrays.asList((SkuRequest) null)));
        addInvalid(cases, "空价格", request -> request.getSkus().get(0).setPrice(null));
        addInvalid(cases, "负价格", request -> request.getSkus().get(0).setPrice(-1L));
        addInvalid(cases, "空库存", request -> request.getSkus().get(0).setStock(null));
        addInvalid(cases, "负库存", request -> request.getSkus().get(0).setStock(-1));
        addInvalid(cases, "未知状态", request -> request.getSkus().get(0).setStatus(2));
        addInvalid(cases, "坏禁用规格", request -> request.getSkus().get(1).setPrice(-1L));
        addInvalid(cases, "规格超长", request -> request.getSkus().get(0).setSpec("规".repeat(129)));
        return cases.stream();
    }

    private static void addInvalid(List<Arguments> cases, String name, Consumer<ProductCreateRequest> change) {
        ProductCreateRequest request = request();
        change.accept(request);
        cases.add(Arguments.of(name, request));
    }

    /** 权限先于输入；买家即使请求为空也不能通过任何业务边界。 */
    @Test
    void rejectsBuyerAndMissingLoginBeforeLookingAtRequest() {
        // Arrange
        UserContext.set(new LoginUser(10L, 999L, "BUYER", "买家"));
        // Act / Assert
        assertEquals(ErrorCode.FORBIDDEN.getCode(), assertThrows(BizException.class, () -> cmd.create(null)).getCode());
        UserContext.clear();
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), assertThrows(BizException.class, () -> cmd.create(null)).getCode());
        verifyNoInteractions(users, categories, templates, products);
    }

    /** 卖家禁用/未认证/依赖故障均在读类目或写入前终止。 */
    @ParameterizedTest
    @EnumSource(value = ErrorCode.class, names = {"UNAUTHORIZED", "FORBIDDEN", "USER_SERVICE_UNAVAILABLE"})
    void rejectsRemoteFailureBeforeAnyDomainAccess(ErrorCode code) {
        // Arrange
        BizException failure = new BizException(code);
        when(users.currentSeller(10L)).thenThrow(failure);
        // Act / Assert
        assertSame(failure, assertThrows(BizException.class, () -> cmd.create(request())));
        verifyNoInteractions(categories, templates, products);
    }

    /** 类目不存在直接传播，不再查询模板或保存商品。 */
    @Test
    void rejectsMissingCategoryBeforeTemplatesAndSave() {
        // Arrange
        allowSeller();
        when(categories.getById(30L)).thenThrow(new BizException(ErrorCode.CATEGORY_NOT_FOUND));
        // Act
        BizException error = assertThrows(BizException.class, () -> cmd.create(request()));
        // Assert
        assertEquals(ErrorCode.CATEGORY_NOT_FOUND.getCode(), error.getCode());
        verifyNoInteractions(templates, products);
    }

    /** 已确认的三个领域拒绝分支，都必须挡在组合保存之前。 */
    @ParameterizedTest
    @EnumSource(value = ErrorCode.class, names = {"FORBIDDEN", "ATTRIBUTE_REQUIRED", "PARAM_ERROR"})
    void preventsSavingWhenDomainRulesFail(ErrorCode expected) {
        // Arrange
        ProductCreateRequest request = request();
        allowSeller();
        Category category = category();
        if (expected == ErrorCode.FORBIDDEN) {
            category.setStatus(CommonStatus.DISABLED);
        }
        if (expected == ErrorCode.PARAM_ERROR) {
            request.getSkus().get(0).setStatus(0);
        }
        AttributeTemplate required = new AttributeTemplate();
        required.setCategoryId(30L);
        required.setName("缺失的必填项");
        required.setRequired(true);
        when(categories.getById(30L)).thenReturn(category);
        when(templates.listByCategoryId(30L)).thenReturn(expected == ErrorCode.ATTRIBUTE_REQUIRED
                ? List.of(required) : List.of());
        // Act
        BizException error = assertThrows(BizException.class, () -> cmd.create(request));
        // Assert
        assertEquals(expected.getCode(), error.getCode());
        verifyNoInteractions(products);
    }

    /** 持久化失败直接抛出，不包装成功或尝试第二遍保存。 */
    @Test
    void propagatesSaveFailureWithoutRetry() {
        // Arrange
        allowSeller();
        allowCategoryAndTemplates(List.of());
        BizException failure = new BizException(ErrorCode.INTERNAL_ERROR);
        when(products.create(any(Product.class))).thenThrow(failure);
        // Act / Assert
        assertSame(failure, assertThrows(BizException.class, () -> cmd.create(request())));
        InOrder order = inOrder(products);
        order.verify(products).create(any(Product.class));
        verifyNoMoreInteractions(products);
    }

    private void allowSeller() {
        when(users.currentSeller(10L)).thenReturn(SellerIdentity.of(10L, 200L));
    }

    private void allowCategoryAndTemplates(List<AttributeTemplate> list) {
        when(categories.getById(30L)).thenReturn(category());
        when(templates.listByCategoryId(30L)).thenReturn(list);
    }

    private Category category() {
        Category category = new Category();
        category.setId(30L);
        category.setStatus(CommonStatus.ENABLED);
        return category;
    }

    private static ProductCreateRequest request() {
        ProductCreateRequest request = new ProductCreateRequest();
        request.setName(" 商品 ");
        request.setCategoryId(30L);
        SkuRequest enabled = new SkuRequest();
        enabled.setPrice(0L);
        enabled.setStock(0);
        SkuRequest disabled = new SkuRequest();
        disabled.setPrice(1L);
        disabled.setStock(1);
        disabled.setStatus(0);
        request.setSkus(List.of(enabled, disabled));
        request.setAttributes(Map.of());
        return request;
    }
}
