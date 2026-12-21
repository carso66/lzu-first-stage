package com.xingyun.training.product.infrastructure.db.repository;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.domain.service.ProductDomainService;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Mock 只验证保存回填/失败边界，真实 SQL、分页和原子扣减另用 H2 验证。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@ExtendWith(MockitoExtension.class)
class ProductPersistenceRepositoryTest {
    /** 不访问数据库即可观察主表保存边界。 */
    @Mock
    private ProductMapper productMapper;
    /** 不 Mock 转换器或值对象。 */
    @Mock
    private SkuMapper skuMapper;
    private ProductRepositoryImpl products;
    private SkuRepositoryImpl skus;

    @BeforeEach
    void setUp() {
        products = new ProductRepositoryImpl(productMapper);
        skus = new SkuRepositoryImpl(skuMapper);
    }

    /** 插入成功后回填，主表保存不能自动写 SKU 或改动内部实体。 */
    @Test
    void fillsProductMetadataOnlyAfterSuccessfulInsert() {
        // Arrange
        Product product = product();
        Sku child = product.getSkus().get(0);
        long before = System.currentTimeMillis();
        when(productMapper.insert(any(ProductPO.class))).thenAnswer(invocation -> {
            ProductPO po = invocation.getArgument(0);
            assertNull(product.getId());
            assertEquals(100L, product.getCreatedAt());
            assertEquals(200L, product.getUpdatedAt());
            assertEquals(9, product.getVersion());
            assertEquals(200L, po.getSellerId());
            assertEquals("{\"面料\":\"棉\"}", po.getAttributes());
            assertEquals(po.getCreatedAt(), po.getUpdatedAt());
            assertEquals(BaseEntity.INITIAL_VERSION, po.getVersion());
            po.setId(70L);
            return 1;
        });
        // Act
        Product saved = products.save(product);
        // Assert
        assertSame(product, saved);
        assertEquals(70L, saved.getId());
        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
        assertTrue(saved.getCreatedAt() >= before && saved.getCreatedAt() <= System.currentTimeMillis());
        assertEquals(BaseEntity.INITIAL_VERSION, saved.getVersion());
        assertNull(child.getId());
        assertNull(child.getProductId());
        verify(productMapper).insert(any(ProductPO.class));
        verifyNoMoreInteractions(productMapper);
        verifyNoInteractions(skuMapper);
    }

    /** SKU 保存只负责单表，不悄悄查询商品、类目或身份。 */
    @Test
    void fillsSkuMetadataOnlyAfterSuccessfulInsert() {
        // Arrange
        Sku sku = sku();
        when(skuMapper.insert(any(SkuPO.class))).thenAnswer(invocation -> {
            SkuPO po = invocation.getArgument(0);
            assertNull(sku.getId());
            assertEquals(100L, sku.getCreatedAt());
            assertEquals(70L, po.getProductId());
            assertEquals(9900L, po.getPrice());
            assertEquals(1, po.getStock());
            assertEquals(BaseEntity.INITIAL_VERSION, po.getVersion());
            po.setId(80L);
            return 1;
        });
        // Act
        Sku saved = skus.save(sku);
        // Assert
        assertSame(sku, saved);
        assertEquals(80L, sku.getId());
        assertEquals(sku.getCreatedAt(), sku.getUpdatedAt());
        assertEquals(BaseEntity.INITIAL_VERSION, sku.getVersion());
        verify(skuMapper).insert(any(SkuPO.class));
        verifyNoMoreInteractions(skuMapper);
        verifyNoInteractions(productMapper);
    }

    /** 数据库异常直接传播；即使驱动改过 PO，失败元数据也不回填输入。 */
    @Test
    void leavesBothInputsUnchangedOnInsertException() {
        // Arrange
        Product product = product();
        Sku sku = sku();
        DataIntegrityViolationException failure = new DataIntegrityViolationException("测试插入失败");
        when(productMapper.insert(any(ProductPO.class))).thenAnswer(invocation -> {
            ProductPO po = invocation.getArgument(0);
            po.setId(70L);
            throw failure;
        });
        when(skuMapper.insert(any(SkuPO.class))).thenAnswer(invocation -> {
            SkuPO po = invocation.getArgument(0);
            po.setId(80L);
            throw failure;
        });
        // Act / Assert
        assertSame(failure, assertThrows(DataIntegrityViolationException.class, () -> products.save(product)));
        assertSame(failure, assertThrows(DataIntegrityViolationException.class, () -> skus.save(sku)));
        assertOriginalMetadata(product, sku);
    }

    /** 零行或未生成合法主键都不能报告保存成功。 */
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void rejectsUnsuccessfulOrMissingGeneratedKey(int affectedRows) {
        // Arrange：故意不回填 PO 主键，包括“返回 1 但没有编号”的驱动异常情况。
        Product product = product();
        Sku sku = sku();
        when(productMapper.insert(any(ProductPO.class))).thenReturn(affectedRows);
        when(skuMapper.insert(any(SkuPO.class))).thenReturn(affectedRows);
        // Act / Assert
        assertCode(ErrorCode.INTERNAL_ERROR, () -> products.save(product));
        assertCode(ErrorCode.INTERNAL_ERROR, () -> skus.save(sku));
        assertOriginalMetadata(product, sku);
    }

    /** 新增端口不能承接覆盖更新；null 或已有 id 在访问 Mapper 前拒绝。 */
    @Test
    void rejectsNullAndAlreadyPersistedInputs() {
        // Arrange
        Product product = product();
        product.setId(1L);
        Sku sku = sku();
        sku.setId(2L);
        // Act / Assert
        assertCode(ErrorCode.PARAM_ERROR, () -> products.save(null));
        assertCode(ErrorCode.PARAM_ERROR, () -> products.save(product));
        assertCode(ErrorCode.PARAM_ERROR, () -> skus.save(null));
        assertCode(ErrorCode.PARAM_ERROR, () -> skus.save(sku));
        verifyNoInteractions(productMapper, skuMapper);
    }

    /** 卖家、类目、所属商品都必须有明确正编号，不默认填 0 或账号。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void rejectsMissingReferencesBeforeMapperAccess(Long id) {
        // Arrange
        Product missingSeller = product();
        missingSeller.setSellerId(id);
        Product missingCategory = product();
        missingCategory.setCategoryId(id);
        Sku sku = sku();
        sku.setProductId(id);
        // Act / Assert
        assertCode(ErrorCode.PARAM_ERROR, () -> products.save(missingSeller));
        assertCode(ErrorCode.PARAM_ERROR, () -> products.save(missingCategory));
        assertCode(ErrorCode.PARAM_ERROR, () -> skus.save(sku));
        assertCode(ErrorCode.PARAM_ERROR, () -> skus.findByProductId(id));
        assertCode(ErrorCode.PARAM_ERROR, () -> skus.deductStock(id, 1));
        assertCode(ErrorCode.PARAM_ERROR, () -> products.updateStatus(id, ProductStatus.ON));
        verifyNoInteractions(productMapper, skuMapper);
    }

    /** 无效页码、扣减量或状态在发 SQL 之前拒绝。 */
    @Test
    void rejectsInvalidTechnicalArguments() {
        // Arrange / Act / Assert
        assertCode(ErrorCode.PARAM_ERROR, () -> products.page(0, 10, null, null, null));
        assertCode(ErrorCode.PARAM_ERROR, () -> products.page(1, 0, null, null, null));
        assertCode(ErrorCode.PARAM_ERROR, () -> skus.deductStock(1L, 0));
        assertCode(ErrorCode.PARAM_ERROR, () -> skus.deductStock(1L, -1));
        assertCode(ErrorCode.PARAM_ERROR, () -> products.updateStatus(1L, null));
        verifyNoInteractions(productMapper, skuMapper);
    }

    /** 状态 patch 只含目标字段，不能把旧聚合整对象转 PO 覆盖其他列。 */
    @Test
    void updatesOnlyStatusAndTimestamp() {
        // Arrange
        when(productMapper.updateById(any(ProductPO.class))).thenReturn(1);
        // Act
        products.updateStatus(70L, ProductStatus.ON);
        // Assert
        ArgumentCaptor<ProductPO> captor = ArgumentCaptor.forClass(ProductPO.class);
        verify(productMapper).updateById(captor.capture());
        ProductPO patch = captor.getValue();
        assertEquals(70L, patch.getId());
        assertEquals("ON", patch.getStatus());
        assertTrue(patch.getUpdatedAt() > 0);
        assertNull(patch.getSellerId());
        assertNull(patch.getCategoryId());
        assertNull(patch.getName());
        assertNull(patch.getAttributes());
        assertNull(patch.getCreatedAt());
        assertNull(patch.getVersion());
        verifyNoMoreInteractions(productMapper);
        verifyNoInteractions(skuMapper);
    }

    /** 更新记录已不存在时不能静默成功。 */
    @Test
    void rejectsZeroRowStatusUpdate() {
        // Arrange
        when(productMapper.updateById(any(ProductPO.class))).thenReturn(0);
        // Act / Assert
        assertCode(ErrorCode.PRODUCT_NOT_FOUND, () -> products.updateStatus(70L, ProductStatus.ON));
    }

    /** Optional 和集合不虚构记录，也不返回 null。 */
    @Test
    void keepsMissingRecordsEmpty() {
        // Arrange
        when(productMapper.selectById(70L)).thenReturn(null);
        when(skuMapper.selectById(80L)).thenReturn(null);
        // Act / Assert
        assertTrue(products.findById(70L).isEmpty());
        assertTrue(skus.findById(80L).isEmpty());
    }

    private Product product() {
        Product product = new Product();
        product.setName("商品");
        product.setCategoryId(30L);
        product.setSellerId(200L);
        product.setStatus(ProductStatus.DRAFT);
        product.setAttributes(Map.of("面料", "棉"));
        product.setSkus(List.of(ProductDomainService.createSku(null, 1L, 1, 1)));
        product.setCreatedAt(100L);
        product.setUpdatedAt(200L);
        product.setVersion(9);
        return product;
    }

    private Sku sku() {
        Sku sku = ProductDomainService.createSku(null, 9900L, 1, 1);
        sku.setProductId(70L);
        sku.setCreatedAt(100L);
        sku.setUpdatedAt(200L);
        sku.setVersion(9);
        return sku;
    }

    private void assertOriginalMetadata(Product product, Sku sku) {
        assertNull(product.getId());
        assertEquals(100L, product.getCreatedAt());
        assertEquals(200L, product.getUpdatedAt());
        assertEquals(9, product.getVersion());
        assertNull(sku.getId());
        assertEquals(100L, sku.getCreatedAt());
        assertEquals(200L, sku.getUpdatedAt());
        assertEquals(9, sku.getVersion());
    }

    private void assertCode(ErrorCode code, Executable action) {
        assertEquals(code.getCode(), assertThrows(BizException.class, action).getCode());
    }
}
