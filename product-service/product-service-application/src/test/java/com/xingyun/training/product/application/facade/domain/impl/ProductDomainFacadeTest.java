package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.query.impl.ProductQueryFacadeImpl;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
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
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * 同聚合保存/补齐与真实 Query/Converter 的纯编排测试，不将 Mock 当作事务证明。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@ExtendWith(MockitoExtension.class)
class ProductDomainFacadeTest {
    @Mock
    private ProductRepository products;
    @Mock
    private SkuRepository skus;
    private ProductDomainFacadeImpl domain;
    private ProductQueryFacadeImpl query;

    @BeforeEach
    void setUp() {
        domain = new ProductDomainFacadeImpl(products, skus);
        query = new ProductQueryFacadeImpl(domain);
    }

    /** 主表先生成编号，每条规格都拿这个编号保存，全部返回后才交付完整聚合。 */
    @Test
    void savesMainBeforeEverySkuAndFillsProductReferences() {
        // Arrange
        Product product = draft();
        List<Sku> input = new ArrayList<>(product.getSkus());
        when(products.save(product)).thenAnswer(invocation -> {
            product.setId(70L);
            return product;
        });
        AtomicLong ids = new AtomicLong(80);
        when(skus.save(any(Sku.class))).thenAnswer(invocation -> {
            Sku sku = invocation.getArgument(0);
            assertEquals(70L, sku.getProductId());
            sku.setId(ids.getAndIncrement());
            return sku;
        });
        // Act
        Product saved = domain.create(product);
        // Assert
        assertSame(product, saved);
        assertEquals(List.of(80L, 81L), saved.getSkus().stream().map(Sku::getId).toList());
        InOrder order = inOrder(products, skus);
        order.verify(products).save(product);
        order.verify(skus).save(input.get(0));
        order.verify(skus).save(input.get(1));
        order.verifyNoMoreInteractions();
    }

    /** 中途异常直接退出，不吞错，也不尝试保存后续规格；真实回滚另由集成测试证明。 */
    @Test
    void stopsAfterSecondSkuFailure() {
        // Arrange
        Product product = draft();
        Sku first = product.getSkus().get(0);
        Sku second = product.getSkus().get(1);
        product.getSkus().add(ProductDomainService.createSku("第三条", 1L, 1, 1));
        when(products.save(product)).thenAnswer(invocation -> {
            product.setId(70L);
            return product;
        });
        when(skus.save(first)).thenAnswer(invocation -> {
            first.setId(80L);
            return first;
        });
        BizException failure = new BizException(ErrorCode.INTERNAL_ERROR);
        when(skus.save(second)).thenThrow(failure);
        // Act / Assert
        assertSame(failure, assertThrows(BizException.class, () -> domain.create(product)));
        verify(skus).save(first);
        verify(skus).save(second);
        verifyNoMoreInteractions(skus);
    }

    /** 混入已持久化实体或缺少规格的内部误调用，必须在任何主表写入前拒绝。 */
    @ParameterizedTest
    @MethodSource("invalidNewAggregates")
    void rejectsInvalidNewAggregateBeforeWriting(Product product) {
        // Arrange / Act
        BizException error = assertThrows(BizException.class, () -> domain.create(product));
        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
        verifyNoInteractions(products, skus);
    }

    private static Stream<Arguments> invalidNewAggregates() {
        Product existing = draft();
        existing.setId(1L);
        Product noSkus = draft();
        noSkus.setSkus(null);
        Product empty = draft();
        empty.setSkus(List.of());
        Product nullSku = draft();
        nullSku.setSkus(Arrays.asList((Sku) null));
        Product oldSku = draft();
        oldSku.getSkus().get(0).setId(1L);
        Product oldProductReference = draft();
        oldProductReference.getSkus().get(0).setProductId(1L);
        return Stream.of(Arguments.of((Object) null), Arguments.of(existing), Arguments.of(noSkus),
                Arguments.of(empty), Arguments.of(nullSku), Arguments.of(oldSku), Arguments.of(oldProductReference));
    }

    /** 仓储违约不能继续使用无主键商品创建规格。 */
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void rejectsIncompleteMainSaveResult(int mode) {
        // Arrange
        Product product = draft();
        Product result = mode == 0 ? null : new Product();
        if (mode == 2) {
            result.setId(0L);
        }
        when(products.save(product)).thenReturn(result);
        // Act
        BizException error = assertThrows(BizException.class, () -> domain.create(product));
        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
        verifyNoInteractions(skus);
    }

    /** 规格仓储未回填编号或返回错归属时，不能返回带 null/错规格的成功响应。 */
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void rejectsIncompleteSkuSaveResult(int mode) {
        // Arrange
        Product product = draft();
        when(products.save(product)).thenAnswer(invocation -> {
            product.setId(70L);
            return product;
        });
        Sku result = mode == 0 ? null : ProductDomainService.createSku(null, 1L, 1, 1);
        if (result != null) {
            result.setProductId(mode == 3 ? 999L : 70L);
            result.setId(mode == 1 ? null : mode == 2 ? 0L : 80L);
        }
        when(skus.save(any(Sku.class))).thenReturn(result);
        // Act
        BizException error = assertThrows(BizException.class, () -> domain.create(product));
        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }

    /** 详情只查主表一次和全部规格一次，不限制商品状态或过滤禁用规格。 */
    @ParameterizedTest
    @EnumSource(ProductStatus.class)
    void queryReturnsCompleteDetailsUsingTwoRepositoryCalls(ProductStatus status) {
        // Arrange
        Product main = draft();
        main.setId(70L);
        main.setStatus(status);
        List<Sku> storedSkus = main.getSkus();
        storedSkus.get(0).setId(80L);
        storedSkus.get(1).setId(81L);
        storedSkus.forEach(sku -> sku.setProductId(70L));
        main.setSkus(List.of());
        when(products.findById(70L)).thenReturn(Optional.of(main));
        when(skus.findByProductId(70L)).thenReturn(storedSkus);
        // Act
        ProductResponse response = query.detail(70L);
        // Assert
        assertEquals(status.name(), response.getStatus());
        assertEquals(2, response.getSkus().size());
        assertEquals(0, response.getSkus().get(1).getStatus());
        assertNotSame(storedSkus, main.getSkus());
        verify(products).findById(70L);
        verify(skus).findByProductId(70L);
        verifyNoMoreInteractions(products, skus);
    }

    /** 没有规格时保留空列表，不制造规格或返回 null。 */
    @Test
    void returnsEmptySkuListWhenRepositoryFindsNone() {
        // Arrange
        when(products.findById(70L)).thenReturn(Optional.of(draft()));
        when(skus.findByProductId(70L)).thenReturn(List.of());
        // Act / Assert
        assertTrue(query.detail(70L).getSkus().isEmpty());
    }

    /** 非法编号不触发任何读取。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void rejectsInvalidDetailId(Long id) {
        // Arrange / Act
        BizException error = assertThrows(BizException.class, () -> query.detail(id));
        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
        verifyNoInteractions(products, skus);
    }

    /** 主表不存在先报商品不存在，不能继续查询规格或拼虚构商品。 */
    @Test
    void rejectsMissingProductBeforeSkuQuery() {
        // Arrange
        when(products.findById(70L)).thenReturn(Optional.empty());
        // Act
        BizException error = assertThrows(BizException.class, () -> query.detail(70L));
        // Assert
        assertEquals(ErrorCode.PRODUCT_NOT_FOUND.getCode(), error.getCode());
        verifyNoInteractions(skus);
    }

    /** 读取结果违反非 null/关联契约时明确报内部异常，不丢节点返回部分详情。 */
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void rejectsBrokenSkuAssembly(int mode) {
        // Arrange
        when(products.findById(70L)).thenReturn(Optional.of(draft()));
        Sku wrongProduct = ProductDomainService.createSku(null, 1L, 1, 1);
        wrongProduct.setProductId(999L);
        when(skus.findByProductId(70L)).thenReturn(mode == 0 ? null
                : mode == 1 ? Arrays.asList((Sku) null) : List.of(wrongProduct));
        // Act
        BizException error = assertThrows(BizException.class, () -> query.detail(70L));
        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }

    private static Product draft() {
        Product product = new Product();
        product.setName("商品");
        product.setCategoryId(30L);
        product.setSellerId(200L);
        product.setStatus(ProductStatus.DRAFT);
        product.setAttributes(Map.of());
        product.setSkus(new ArrayList<>(List.of(ProductDomainService.createSku(null, 0L, 0, 1),
                ProductDomainService.createSku("禁用规格", 1L, 1, 0))));
        return product;
    }
}
