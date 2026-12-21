package com.xingyun.training.product.application.facade;

import com.xingyun.training.product.application.facade.cmd.impl.ProductCmdFacadeImpl;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.impl.ProductDomainFacadeImpl;
import com.xingyun.training.product.application.facade.query.impl.ProductQueryFacadeImpl;
import com.xingyun.training.product.application.security.CurrentSellerResolver;
import com.xingyun.training.product.application.security.LoginAccessChecker;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Mock仓储边界，连接真实Cmd/Query、商品领域门面、domain及静态MapStruct。
 * 不启动Spring；调用顺序不冒充真实事务或数据库行锁证据。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@ExtendWith(MockitoExtension.class)
class ProductSkuApplicationTest {
    @Mock private ProductRepository products;
    @Mock private SkuRepository skus;
    @Mock private CategoryDomainFacade categories;
    @Mock private AttributeTemplateDomainFacade templates;
    @Mock private LoginAccessChecker access;
    @Mock private CurrentSellerResolver sellers;
    private ProductDomainFacadeImpl domain;
    private ProductCmdFacadeImpl cmd;
    private ProductQueryFacadeImpl query;

    @BeforeEach
    void setUp() {
        domain = new ProductDomainFacadeImpl(products, skus);
        cmd = new ProductCmdFacadeImpl(categories, templates, domain, access, sellers);
        query = new ProductQueryFacadeImpl(domain);
    }

    /** 三种商品状态与SKU两种状态、零/正库存组合，正常不可售仍返回全部字段。 */
    @ParameterizedTest
    @MethodSource("queryStates")
    void queryCombinesOnlyTargetSkuAndMainRow(ProductStatus state, CommonStatus enabled, int stock) {
        Product product = product(state);
        Sku sku = sku(enabled, stock);
        when(skus.findById(20L)).thenReturn(Optional.of(sku));
        when(products.findById(10L)).thenReturn(Optional.of(product));

        SkuResponse response = query.getSku(20L);

        assertEquals(20L, response.getId());
        assertEquals(10L, response.getProductId());
        assertEquals(" 红 / L ", response.getSpec());
        assertEquals(0L, response.getPrice());
        assertEquals(stock, response.getStock());
        assertEquals(enabled.getCode(), response.getStatus());
        assertEquals(state.name(), response.getProductStatus());
        assertEquals(state == ProductStatus.ON && enabled == CommonStatus.ENABLED && stock > 0,
                response.isSellable());
        response.setStock(999);
        assertEquals(stock, sku.getStock().getValue());
        InOrder order = inOrder(skus, products);
        order.verify(skus).findById(20L);
        order.verify(products).findById(10L);
        verifyNoMoreInteractions(skus, products);
        verifyNoInteractions(categories, templates, access, sellers);
    }

    private static Stream<Arguments> queryStates() {
        return Stream.of(ProductStatus.values()).flatMap(state -> Stream.of(CommonStatus.values())
                .flatMap(enabled -> Stream.of(0, 1).map(stock -> Arguments.of(state, enabled, stock))));
    }

    /** 快照库存零也必须执行条件更新，由零行映射4202；成功不在内存改原库存。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void deductionLocksProductBeforeConditionalUpdateAndMapsZeroRows(boolean updated) {
        Sku sku = sku(CommonStatus.ENABLED, 0);
        when(skus.findById(20L)).thenReturn(Optional.of(sku));
        when(products.findByIdForUpdate(10L)).thenReturn(Optional.of(product(ProductStatus.ON)));
        when(skus.deductStock(20L, Integer.MAX_VALUE)).thenReturn(updated);

        if (updated) {
            assertTrue(cmd.deductStock(20L, request(Integer.MAX_VALUE)));
        } else {
            assertCode(ErrorCode.STOCK_NOT_ENOUGH, () -> cmd.deductStock(20L, request(Integer.MAX_VALUE)));
        }

        InOrder order = inOrder(skus, products);
        order.verify(skus).findById(20L);
        order.verify(products).findByIdForUpdate(10L);
        order.verify(skus).deductStock(20L, Integer.MAX_VALUE);
        verifyNoMoreInteractions(skus, products);
        verifyNoInteractions(categories, templates, access, sellers);
        assertEquals(0, sku.getStock().getValue());
    }

    /** 非法编号以及本地调用绕过Bean Validation的非法请求，均在任何仓储读取前400。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L, Long.MIN_VALUE})
    void rejectsInvalidSkuIdBeforeAllReads(Long id) {
        assertCode(ErrorCode.PARAM_ERROR, () -> query.getSku(id));
        assertCode(ErrorCode.PARAM_ERROR, () -> cmd.deductStock(id, request(1)));
        verifyNoInteractions(products, skus, categories, templates, access, sellers);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void rejectsInvalidQuantityBeforeAllReads(Integer quantity) {
        assertCode(ErrorCode.PARAM_ERROR, () -> cmd.deductStock(20L, request(quantity)));
        verifyNoInteractions(products, skus);
    }

    @Test
    void rejectsNullRequestBeforeAllReads() {
        assertCode(ErrorCode.PARAM_ERROR, () -> cmd.deductStock(20L, null));
        verifyNoInteractions(products, skus);
    }

    /** 两个入口缺SKU均4201；已有SKU但所属主表不存在为关系损坏500，不混淆4101。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void distinguishesMissingSkuFromOrphanedSku(boolean deduction) {
        when(skus.findById(20L)).thenReturn(Optional.empty());
        assertCode(ErrorCode.SKU_NOT_FOUND, () -> invoke(deduction));
        verifyNoInteractions(products);
        when(skus.findById(20L)).thenReturn(Optional.of(sku(CommonStatus.ENABLED, 1)));
        if (deduction) {
            when(products.findByIdForUpdate(10L)).thenReturn(Optional.empty());
        } else {
            when(products.findById(10L)).thenReturn(Optional.empty());
        }
        assertCode(ErrorCode.INTERNAL_ERROR, () -> invoke(deduction));
        verify(skus, never()).deductStock(anyLong(), anyInt());
    }

    /** 所属编号错误在读商品之前失败；仓储返回另一商品也拒绝，不装成完整查询或尝试扣减。 */
    @ParameterizedTest
    @ValueSource(strings = {"wrong-sku", "missing-owner", "zero-owner", "wrong-product"})
    void rejectsRepositoryRelationshipViolations(String mode) {
        Sku sku = sku(CommonStatus.ENABLED, 1);
        switch (mode) {
            case "wrong-sku" -> sku.setId(999L);
            case "missing-owner" -> sku.setProductId(null);
            case "zero-owner" -> sku.setProductId(0L);
            case "wrong-product" -> {
                Product wrong = product(ProductStatus.ON);
                wrong.setId(999L);
                when(products.findById(10L)).thenReturn(Optional.of(wrong));
                when(products.findByIdForUpdate(10L)).thenReturn(Optional.of(wrong));
            }
            default -> throw new AssertionError(mode);
        }
        when(skus.findById(20L)).thenReturn(Optional.of(sku));
        assertCode(ErrorCode.INTERNAL_ERROR, () -> query.getSku(20L));
        assertCode(ErrorCode.INTERNAL_ERROR, () -> cmd.deductStock(20L, request(1)));
        verify(skus, never()).deductStock(anyLong(), anyInt());
        if (!mode.equals("wrong-product")) {
            verifyNoInteractions(products);
        }
    }

    /** 持锁读取到草稿/下架或禁用规格，均403且不能调用UPDATE。 */
    @ParameterizedTest
    @ValueSource(strings = {"DRAFT", "OFF", "disabled-sku"})
    void refusesUnavailableStateBeforeUpdate(String mode) {
        when(skus.findById(20L)).thenReturn(Optional.of(sku(
                mode.equals("disabled-sku") ? CommonStatus.DISABLED : CommonStatus.ENABLED, 1)));
        when(products.findByIdForUpdate(10L)).thenReturn(Optional.of(product(
                mode.equals("disabled-sku") ? ProductStatus.ON : ProductStatus.valueOf(mode))));
        assertCode(ErrorCode.FORBIDDEN, () -> cmd.deductStock(20L, request(1)));
        verify(skus, never()).deductStock(anyLong(), anyInt());
    }

    /** 条件更新异常原样传播，不静默重试；内部用例不访问用户身份、模板或类目。 */
    @Test
    void propagatesPersistenceFailureWithoutRetry() {
        when(skus.findById(20L)).thenReturn(Optional.of(sku(CommonStatus.ENABLED, 1)));
        when(products.findByIdForUpdate(10L)).thenReturn(Optional.of(product(ProductStatus.ON)));
        IllegalStateException failure = new IllegalStateException("test database failure");
        when(skus.deductStock(20L, 1)).thenThrow(failure);
        assertSame(failure, assertThrows(IllegalStateException.class, () -> cmd.deductStock(20L, request(1))));
        verify(skus).deductStock(20L, 1);
        verifyNoInteractions(categories, templates, access, sellers);
    }

    /** 门面不能绕过编号/数量边界直接调用库存端口。 */
    @Test
    void domainFacadeRejectsInvalidDirectWritesAndReferences() {
        assertCode(ErrorCode.PARAM_ERROR, () -> domain.deductStock(0L, 1));
        assertCode(ErrorCode.PARAM_ERROR, () -> domain.deductStock(20L, 0));
        assertCode(ErrorCode.INTERNAL_ERROR, () -> domain.getSkuProduct(null));
        assertCode(ErrorCode.INTERNAL_ERROR, () -> domain.getSkuProductForUpdate(new Sku()));
        verifyNoInteractions(products, skus);
    }

    private void invoke(boolean deduction) {
        if (deduction) {
            cmd.deductStock(20L, request(1));
        } else {
            query.getSku(20L);
        }
    }

    private Product product(ProductStatus state) {
        Product product = new Product();
        product.setId(10L);
        product.setStatus(state);
        return product;
    }

    private Sku sku(CommonStatus state, int stock) {
        Sku sku = ProductDomainService.createSku(" 红 / L ", 0L, stock, state.getCode());
        sku.setId(20L);
        sku.setProductId(10L);
        return sku;
    }

    private StockDeductRequest request(Integer quantity) {
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(quantity);
        return request;
    }

    private void assertCode(ErrorCode expected, Runnable action) {
        assertEquals(expected.getCode(), assertThrows(BizException.class, action::run).getCode());
    }
}
