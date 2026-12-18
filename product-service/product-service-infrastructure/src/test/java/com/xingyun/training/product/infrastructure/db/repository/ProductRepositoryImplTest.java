package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：ProductRepositoryImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
class ProductRepositoryImplTest {

    private static final long PRODUCT_ID = 100L;
    private static final long SKU_ID_1 = 1001L;
    private static final long SKU_ID_2 = 1002L;
    private static final long CATEGORY_ID = 3L;
    private static final int INITIAL_VERSION = 0;

    private final ProductMapper productMapper = mock(ProductMapper.class);
    private final SkuMapper skuMapper = mock(SkuMapper.class);
    private final ProductRepositoryImpl repository = new ProductRepositoryImpl(productMapper, skuMapper);

    private ProductPO productPO(ProductStatusEnum status) {
        ProductPO po = new ProductPO();
        po.setId(PRODUCT_ID);
        po.setName("纯棉短袖 T 恤");
        po.setCategoryId(CATEGORY_ID);
        po.setStatus(status.name());
        po.setAttributes("{\"颜色\":\"白色\",\"尺码\":\"M\"}");
        po.setCreatedAt(1700000000000L);
        po.setUpdatedAt(1700000000000L);
        po.setVersion(INITIAL_VERSION);
        return po;
    }

    private SkuPO skuPO(long skuId, long productId, String spec, long price, int stock) {
        SkuPO po = new SkuPO();
        po.setId(skuId);
        po.setProductId(productId);
        po.setSpec(spec);
        po.setPrice(price);
        po.setStock(stock);
        po.setStatus(CommonStatusEnum.ENABLED.getCode());
        po.setCreatedAt(1700000000000L);
        po.setUpdatedAt(1700000000000L);
        po.setVersion(INITIAL_VERSION);
        return po;
    }

    @Test
    void shouldFindProductWithAllSkusById() {
        // Arrange
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(productPO(ProductStatusEnum.ON));
        when(skuMapper.selectList(any())).thenReturn(List.of(
                skuPO(SKU_ID_1, PRODUCT_ID, "白色 M 码", 9900L, 1),
                skuPO(SKU_ID_2, PRODUCT_ID, "黑色 L 码", 9900L, 10)
        ));

        // Act
        Optional<Product> result = repository.findById(PRODUCT_ID);

        // Assert
        assertTrue(result.isPresent());
        Product product = result.get();
        assertEquals(PRODUCT_ID, product.getId());
        assertEquals(ProductStatusEnum.ON, product.getStatus());
        assertEquals("白色", product.getAttributes().get("颜色"));
        assertEquals(2, product.getSkus().size());
        assertEquals(9900L, product.getSkus().get(0).getPrice().getCents());
    }

    @Test
    void shouldPageProductsAndBatchLoadSkus() {
        // Arrange
        Page<ProductPO> poPage = new Page<>(1, 10, 1L);
        poPage.setRecords(List.of(productPO(ProductStatusEnum.ON)));
        when(productMapper.selectPage(any(), any())).thenReturn(poPage);
        when(skuMapper.selectList(any())).thenReturn(List.of(
                skuPO(SKU_ID_1, PRODUCT_ID, "白色 M 码", 9900L, 1)
        ));

        // Act
        PageResult<Product> page = repository.page(1, 10, "短袖", ProductStatusEnum.ON, CATEGORY_ID);

        // Assert
        assertEquals(1L, page.getTotal());
        assertEquals(1, page.getPage());
        assertEquals(10, page.getSize());
        assertEquals(1, page.getList().size());
        assertEquals(1, page.getList().get(0).getSkus().size());
        verify(skuMapper).selectList(any());
    }

    @Test
    void shouldPreserveTotalOnEmptyPageWithoutQueryingSkus() {
        // Arrange
        Page<ProductPO> emptyPage = new Page<>(2, 10, 5L);
        emptyPage.setRecords(List.of());
        when(productMapper.selectPage(any(), any())).thenReturn(emptyPage);

        // Act
        PageResult<Product> page = repository.page(2, 10, null, null, null);

        // Assert
        assertTrue(page.getList().isEmpty());
        assertEquals(5L, page.getTotal());
        assertEquals(2, page.getPage());
        assertEquals(10, page.getSize());
        verifyNoInteractions(skuMapper);
    }

    @Test
    void shouldSaveProductAndSkusAndBackfillIds() {
        // Arrange
        Sku sku1 = new Sku();
        sku1.setSpec("白色 M 码");
        sku1.setPrice(Price.of(9900L));
        sku1.setStock(Stock.of(1));
        sku1.setStatus(CommonStatusEnum.ENABLED);

        Sku sku2 = new Sku();
        sku2.setSpec("黑色 L 码");
        sku2.setPrice(Price.of(9900L));
        sku2.setStock(Stock.of(10));
        sku2.setStatus(CommonStatusEnum.ENABLED);

        Product product = new Product();
        product.setName("纯棉短袖 T 恤");
        product.setCategoryId(CATEGORY_ID);
        product.setStatus(ProductStatusEnum.DRAFT);
        product.setAttributes(Map.of("颜色", "白色"));
        product.setSkus(List.of(sku1, sku2));

        doAnswer(invocation -> {
            ProductPO po = invocation.getArgument(0);
            po.setId(PRODUCT_ID);
            return 1;
        }).when(productMapper).insert(any(ProductPO.class));

        doAnswer(invocation -> {
            SkuPO po = invocation.getArgument(0);
            po.setId("白色 M 码".equals(po.getSpec()) ? SKU_ID_1 : SKU_ID_2);
            return 1;
        }).when(skuMapper).insert(any(SkuPO.class));

        // Act
        Product saved = repository.save(product);

        // Assert
        assertEquals(PRODUCT_ID, saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertEquals(INITIAL_VERSION, saved.getVersion());
        assertEquals(SKU_ID_1, sku1.getId());
        assertEquals(PRODUCT_ID, sku1.getProductId());
        assertEquals(SKU_ID_2, sku2.getId());
        assertEquals(PRODUCT_ID, sku2.getProductId());
    }

    @Test
    void shouldFindOwningProductBySkuId() {
        // Arrange
        when(skuMapper.selectById(SKU_ID_1)).thenReturn(skuPO(SKU_ID_1, PRODUCT_ID, "白色 M 码", 9900L, 1));
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(productPO(ProductStatusEnum.ON));
        when(skuMapper.selectList(any())).thenReturn(List.of(
                skuPO(SKU_ID_1, PRODUCT_ID, "白色 M 码", 9900L, 1)
        ));

        // Act
        Optional<Product> found = repository.findBySkuId(SKU_ID_1);
        Optional<Product> missing = repository.findBySkuId(9999L);

        // Assert
        assertTrue(found.isPresent());
        assertEquals(PRODUCT_ID, found.get().getId());
        assertEquals(1, found.get().getSkus().size());
        assertTrue(missing.isEmpty());
    }

    @Test
    void shouldDeductStockWhenProductIsOnShelfAndConditionalUpdateSucceeds() {
        // Arrange
        when(skuMapper.selectById(SKU_ID_1)).thenReturn(skuPO(SKU_ID_1, PRODUCT_ID, "白色 M 码", 9900L, 1));
        when(productMapper.selectOne(any())).thenReturn(productPO(ProductStatusEnum.ON));
        when(skuMapper.update(any(SkuPO.class), any())).thenReturn(1);

        // Act
        boolean deducted = repository.deductStock(SKU_ID_1, 1);

        // Assert
        assertTrue(deducted);
        ArgumentCaptor<SkuPO> captor = ArgumentCaptor.forClass(SkuPO.class);
        verify(productMapper).selectOne(any());
        verify(skuMapper).update(captor.capture(), any());
        assertNotNull(captor.getValue().getUpdatedAt());
    }

    @Test
    void shouldRejectDeductStockWhenProductIsOffShelfOrDraft() {
        // Arrange
        when(skuMapper.selectById(SKU_ID_1)).thenReturn(skuPO(SKU_ID_1, PRODUCT_ID, "白色 M 码", 9900L, 5));
        when(productMapper.selectOne(any())).thenReturn(productPO(ProductStatusEnum.OFF));

        // Act
        boolean deducted = repository.deductStock(SKU_ID_1, 1);

        // Assert
        assertFalse(deducted);
        verify(productMapper).selectOne(any());
        verify(skuMapper, never()).update(any(), any());
    }

    @Test
    void shouldReturnFalseWhenConditionalUpdateAffectsZeroRows() {
        // Arrange
        when(skuMapper.selectById(SKU_ID_1)).thenReturn(skuPO(SKU_ID_1, PRODUCT_ID, "白色 M 码", 9900L, 0));
        when(productMapper.selectOne(any())).thenReturn(productPO(ProductStatusEnum.ON));
        when(skuMapper.update(any(SkuPO.class), any())).thenReturn(0);

        // Act
        boolean deducted = repository.deductStock(SKU_ID_1, 1);

        // Assert
        assertFalse(deducted);
    }

    @Test
    void shouldReturnFalseWhenDeductQuantityInvalidOrSkuMissing() {
        // Arrange
        when(skuMapper.selectById(SKU_ID_1)).thenReturn(null);

        // Act
        boolean zeroQty = repository.deductStock(SKU_ID_1, 0);
        boolean missingSku = repository.deductStock(SKU_ID_1, 1);

        // Assert
        assertFalse(zeroQty);
        assertFalse(missingSku);
        verifyNoInteractions(productMapper);
    }

    @Test
    void shouldUpdateOnlyStatusAndUpdatedAt() {
        // Arrange
        when(productMapper.updateById(any(ProductPO.class))).thenReturn(1);

        // Act
        repository.updateStatus(PRODUCT_ID, ProductStatusEnum.ON);

        // Assert
        ArgumentCaptor<ProductPO> captor = ArgumentCaptor.forClass(ProductPO.class);
        verify(productMapper).updateById(captor.capture());
        ProductPO changes = captor.getValue();
        assertEquals(PRODUCT_ID, changes.getId());
        assertEquals(ProductStatusEnum.ON.name(), changes.getStatus());
        assertNotNull(changes.getUpdatedAt());
        assertNull(changes.getName());
        assertNull(changes.getCategoryId());
        assertNull(changes.getAttributes());
    }

    @Test
    void shouldThrowProductNotFoundWhenUpdateStatusAffectsZeroRows() {
        // Arrange
        when(productMapper.updateById(any(ProductPO.class))).thenReturn(0);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> repository.updateStatus(PRODUCT_ID, ProductStatusEnum.OFF));

        // Assert
        assertEquals(ProductServiceErrorCode.PRODUCT_NOT_FOUND.getCode(), ex.getCode());
    }
}
