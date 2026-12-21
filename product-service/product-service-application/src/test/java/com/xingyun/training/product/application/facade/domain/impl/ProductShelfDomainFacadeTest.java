package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * 上下架所需单聚合装配能力，不用Mock调用次数冒充真实持锁事务。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@ExtendWith(MockitoExtension.class)
class ProductShelfDomainFacadeTest {
    @Mock private ProductRepository products;
    @Mock private SkuRepository skus;
    private ProductDomainFacadeImpl facade;

    @BeforeEach
    void setUp() {
        facade = new ProductDomainFacadeImpl(products, skus);
    }

    /** 锁读取只委托锁端口，尚未验归属前不自动加载SKU。 */
    @Test
    void locksMainWithoutImplicitSkuReadOrOrdinaryLookup() {
        Product product = main();
        when(products.findByIdForUpdate(100L)).thenReturn(Optional.of(product));
        assertSame(product, facade.getByIdForUpdate(100L));
        verify(products).findByIdForUpdate(100L);
        verifyNoMoreInteractions(products);
        verifyNoInteractions(skus);
    }

    /** 目标不存在与仓储错主键分别报404/500，不继续组装虚构商品。 */
    @Test
    void rejectsMissingAndMismatchedLockedProduct() {
        when(products.findByIdForUpdate(100L)).thenReturn(Optional.empty());
        assertCode(ErrorCode.PRODUCT_NOT_FOUND, () -> facade.getByIdForUpdate(100L));
        Product wrong = main();
        wrong.setId(999L);
        when(products.findByIdForUpdate(100L)).thenReturn(Optional.of(wrong));
        assertCode(ErrorCode.INTERNAL_ERROR, () -> facade.getByIdForUpdate(100L));
        verifyNoInteractions(skus);
    }

    /** 主表与列表分别装入，不重复读取商品，禁用规格不在装配层过滤。 */
    @Test
    void loadsSkuListOnceAndCopiesContainerWithoutRequeryingMain() {
        Product product = main();
        Sku sku = new Sku();
        sku.setProductId(100L);
        List<Sku> stored = new ArrayList<>(List.of(sku));
        when(skus.findByProductId(100L)).thenReturn(stored);
        facade.loadSkus(product);
        assertEquals(stored, product.getSkus());
        assertNotSame(stored, product.getSkus());
        stored.clear();
        assertEquals(1, product.getSkus().size());
        verify(skus).findByProductId(100L);
        verifyNoMoreInteractions(skus);
        verifyNoInteractions(products);
    }

    /** 坏批次整批失败，不覆盖原先列表或丢弃坏节点。 */
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void rejectsBadSkuBatchWithoutMutatingExistingList(int mode) {
        Product product = main();
        List<Sku> before = List.of(new Sku());
        product.setSkus(before);
        Sku wrong = new Sku();
        wrong.setProductId(999L);
        when(skus.findByProductId(100L)).thenReturn(mode == 0 ? null : mode == 1
                ? Arrays.asList((Sku) null) : List.of(wrong));
        assertCode(ErrorCode.INTERNAL_ERROR, () -> facade.loadSkus(product));
        assertSame(before, product.getSkus());
    }

    /** 编号错误不调用锁端口、装配或状态写入。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void rejectsInvalidIdsBeforeRepository(Long id) {
        assertCode(ErrorCode.PARAM_ERROR, () -> facade.getByIdForUpdate(id));
        assertCode(ErrorCode.PARAM_ERROR, () -> facade.updateStatus(id, ProductStatus.ON));
        Product product = main();
        product.setId(id);
        assertCode(ErrorCode.PARAM_ERROR, () -> facade.loadSkus(product));
        verifyNoInteractions(products, skus);
    }

    /** null参数拒绝，写入只委托局部状态能力，错误不被包装成功。 */
    @Test
    void forwardsStatusPatchAndPropagatesRepositoryFailures() {
        assertCode(ErrorCode.PARAM_ERROR, () -> facade.updateStatus(100L, null));
        assertCode(ErrorCode.PARAM_ERROR, () -> facade.loadSkus(null));
        facade.updateStatus(100L, ProductStatus.ON);
        verify(products).updateStatus(100L, ProductStatus.ON);
        BizException failure = new BizException(ErrorCode.INTERNAL_ERROR);
        doThrow(failure).when(products).updateStatus(100L, ProductStatus.OFF);
        assertSame(failure, assertThrows(BizException.class,
                () -> facade.updateStatus(100L, ProductStatus.OFF)));
        when(products.findByIdForUpdate(100L)).thenThrow(failure);
        assertSame(failure, assertThrows(BizException.class, () -> facade.getByIdForUpdate(100L)));
    }

    private Product main() {
        Product product = new Product();
        product.setId(100L);
        return product;
    }

    private void assertCode(ErrorCode code, Runnable action) {
        assertEquals(code.getCode(), assertThrows(BizException.class, action::run).getCode());
    }
}
