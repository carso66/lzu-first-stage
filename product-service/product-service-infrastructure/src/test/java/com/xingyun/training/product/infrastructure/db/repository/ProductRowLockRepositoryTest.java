package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 验证锁端口的事务前置条件、绑定参数与失败传播；真实阻塞/释放另由H2双事务验证。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@ExtendWith(MockitoExtension.class)
class ProductRowLockRepositoryTest {
    @Mock private ProductMapper mapper;
    private ProductRepositoryImpl repository;

    /** 无Spring的Lambda Wrapper测试需要真实列元信息，不能靠字符串伪造SQL。 */
    @BeforeAll
    static void initializeMetadata() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "row-lock-test"),
                ProductPO.class);
    }

    @BeforeEach
    void setUp() {
        repository = new ProductRepositoryImpl(mapper);
    }

    /** Mock线程事务状态仅用于边界单测，不能当作真的持有数据库锁。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rejectsNoTransactionOrReadOnlyBeforeMapper(boolean active) {
        try (MockedStatic<TransactionSynchronizationManager> tx = mockStatic(TransactionSynchronizationManager.class)) {
            tx.when(TransactionSynchronizationManager::isActualTransactionActive).thenReturn(active);
            if (active) {
                tx.when(TransactionSynchronizationManager::isCurrentTransactionReadOnly).thenReturn(true);
            }
            assertCode(ErrorCode.INTERNAL_ERROR, () -> repository.findByIdForUpdate(7L));
            verifyNoInteractions(mapper);
        }
    }

    /** 非正编号先拒绝，不能生成无条件锁表查询。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void rejectsInvalidIdBeforeMapper(Long id) {
        assertCode(ErrorCode.PARAM_ERROR, () -> repository.findByIdForUpdate(id));
        verifyNoInteractions(mapper);
    }

    /** 固定FOR UPDATE、正编号绑定为参数，转换器返回完整主表且SKU为空。 */
    @Test
    void bindsIdAndMapsMainSnapshotWithoutLoadingSku() {
        try (MockedStatic<TransactionSynchronizationManager> tx = writableTransaction()) {
            ProductPO po = new ProductPO();
            po.setId(7L);
            po.setSellerId(200L);
            po.setCategoryId(30L);
            po.setName("商品");
            po.setStatus("OFF");
            po.setAttributes("{\"面料\":\"棉\"}");
            po.setCreatedAt(1000L);
            po.setUpdatedAt(2000L);
            po.setVersion(3);
            when(mapper.selectOne(any())).thenAnswer(invocation -> {
                LambdaQueryWrapper<ProductPO> query = invocation.getArgument(0);
                assertTrue(query.getSqlSegment().endsWith("FOR UPDATE"));
                assertTrue(query.getSqlSegment().contains("#{ew.paramNameValuePairs."));
                assertEquals(1, query.getParamNameValuePairs().size());
                assertTrue(query.getParamNameValuePairs().containsValue(7L));
                return po;
            });
            var product = repository.findByIdForUpdate(7L).orElseThrow();
            assertEquals(7L, product.getId());
            assertEquals(200L, product.getSellerId());
            assertEquals(30L, product.getCategoryId());
            assertEquals("商品", product.getName());
            assertEquals(ProductStatus.OFF, product.getStatus());
            assertEquals(Map.of("面料", "棉"), product.getAttributes());
            assertEquals(1000L, product.getCreatedAt());
            assertEquals(2000L, product.getUpdatedAt());
            assertEquals(3, product.getVersion());
            assertTrue(product.getSkus().isEmpty());
            verify(mapper).selectOne(any());
            verifyNoMoreInteractions(mapper);
        }
    }

    /** 空结果保持Optional.empty，数据库错误原样传播，不降级为无锁普通查询。 */
    @Test
    void preservesMissingResultAndDatabaseFailure() {
        try (MockedStatic<TransactionSynchronizationManager> tx = writableTransaction()) {
            when(mapper.selectOne(any())).thenReturn(null);
            assertTrue(repository.findByIdForUpdate(7L).isEmpty());
            var failure = new DataAccessResourceFailureException("测试数据库故障");
            when(mapper.selectOne(any())).thenThrow(failure);
            assertSame(failure, assertThrows(DataAccessResourceFailureException.class,
                    () -> repository.findByIdForUpdate(7L)));
            verify(mapper, times(2)).selectOne(any());
            verifyNoMoreInteractions(mapper);
        }
    }

    /** 损坏存储数据依旧500，不因为锁读取而走宽松转换。 */
    @Test
    void propagatesCorruptStorageFailure() {
        try (MockedStatic<TransactionSynchronizationManager> tx = writableTransaction()) {
            ProductPO po = new ProductPO();
            po.setStatus("UNKNOWN");
            when(mapper.selectOne(any())).thenReturn(po);
            assertCode(ErrorCode.INTERNAL_ERROR, () -> repository.findByIdForUpdate(7L));
        }
    }

    private MockedStatic<TransactionSynchronizationManager> writableTransaction() {
        var tx = mockStatic(TransactionSynchronizationManager.class);
        tx.when(TransactionSynchronizationManager::isActualTransactionActive).thenReturn(true);
        return tx;
    }

    private void assertCode(ErrorCode code, Runnable action) {
        assertEquals(code.getCode(), assertThrows(BizException.class, action::run).getCode());
    }
}
