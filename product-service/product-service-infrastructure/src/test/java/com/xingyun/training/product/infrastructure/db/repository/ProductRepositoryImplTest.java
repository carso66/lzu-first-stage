package com.xingyun.training.product.infrastructure.db.repository;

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
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：ProductRepositoryImpl 的聚合落库与 SKU 装配。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductRepositoryImplTest {

    private final ProductMapper productMapper = mock(ProductMapper.class);
    private final SkuMapper skuMapper = mock(SkuMapper.class);
    private final ProductRepositoryImpl repository = new ProductRepositoryImpl(productMapper, skuMapper);

    @Test
    void saveInsertProductThenSkusAndBackfillIds() {
        // Arrange
        doAnswer(invocation -> {
            ProductPO po = invocation.getArgument(0);
            po.setId(100L);
            return 1;
        }).when(productMapper).insert(any(ProductPO.class));
        AtomicLong skuId = new AtomicLong(500L);
        doAnswer(invocation -> {
            SkuPO po = invocation.getArgument(0);
            po.setId(skuId.getAndIncrement());
            return 1;
        }).when(skuMapper).insert(any(SkuPO.class));

        Product product = new Product();
        product.setName("纯棉短袖");
        product.setCategoryId(3L);
        product.setStatus("DRAFT");
        product.setSkus(List.of(newSku("颜色:白;尺码:M", 9900L, 1), newSku("颜色:黑;尺码:L", 8900L, 10)));

        // Act
        Product saved = repository.save(product);

        // Assert
        assertEquals(100L, saved.getId());
        assertEquals(2, saved.getSkus().size());
        assertEquals(100L, saved.getSkus().get(0).getProductId());
        assertEquals(500L, saved.getSkus().get(0).getId());
        assertEquals(501L, saved.getSkus().get(1).getId());
    }

    @Test
    void findByIdAssemblesSkus() {
        // Arrange
        ProductPO productPo = new ProductPO();
        productPo.setId(100L);
        productPo.setName("纯棉短袖");
        productPo.setStatus("DRAFT");
        when(productMapper.selectById(100L)).thenReturn(productPo);
        SkuPO skuPo = new SkuPO();
        skuPo.setId(500L);
        skuPo.setProductId(100L);
        skuPo.setPrice(9900L);
        skuPo.setStock(1);
        when(skuMapper.selectList(any())).thenReturn(List.of(skuPo));

        // Act
        Product product = repository.findById(100L).orElseThrow();

        // Assert
        assertEquals(1, product.getSkus().size());
        assertEquals(9900L, product.getSkus().get(0).getPrice().getValue());
    }

    @Test
    void findByIdReturnsEmptyWhenProductMissing() {
        // Arrange
        when(productMapper.selectById(404L)).thenReturn(null);

        // Act & Assert
        assertTrue(repository.findById(404L).isEmpty());
    }

    @Test
    void updateStatusWritesOnlyStatusColumn() {
        // Act
        repository.updateStatus(100L, "ON");

        // Assert
        ArgumentCaptor<ProductPO> captor = ArgumentCaptor.forClass(ProductPO.class);
        verify(productMapper).updateById(captor.capture());
        assertEquals("ON", captor.getValue().getStatus());
        assertNull(captor.getValue().getName());
    }

    private Sku newSku(String spec, long price, int stock) {
        Sku sku = new Sku();
        sku.setSpec(spec);
        sku.setPrice(Price.of(price));
        sku.setStock(Stock.of(stock));
        sku.setStatus(1);
        return sku;
    }
}
