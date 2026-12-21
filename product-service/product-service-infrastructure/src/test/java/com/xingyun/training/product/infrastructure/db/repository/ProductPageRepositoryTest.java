package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 不启动Spring：验证分页边界在Mapper前拒绝、批量查询只调用一次及存储错误不被吞掉。 */
@ExtendWith(MockitoExtension.class)
class ProductPageRepositoryTest {
    @Mock private ProductMapper productMapper;
    @Mock private SkuMapper skuMapper;
    private ProductRepositoryImpl products;
    private SkuRepositoryImpl skus;

    /** 纯Mock测试没有MyBatis启动过程，需要为Lambda列引用初始化真实表元信息。 */
    @BeforeAll
    static void initializeMetadata() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "test"), SkuPO.class);
    }

    @BeforeEach
    void setUp() {
        products = new ProductRepositoryImpl(productMapper);
        skus = new SkuRepositoryImpl(skuMapper);
    }

    /** 参数错误不能被自动修正，也不能先访问商品/类目表再报错。 */
    @ParameterizedTest
    @MethodSource("invalidPages")
    void rejectsInvalidPageArgumentsBeforeMapper(int page, int size, Long categoryId) {
        BizException error = assertThrows(BizException.class,
                () -> products.page(page, size, null, null, categoryId));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
        verifyNoInteractions(productMapper, skuMapper);
    }

    private static Stream<Arguments> invalidPages() {
        return Stream.of(
                Arguments.of(0, 10, null), Arguments.of(-1, 10, null),
                Arguments.of(1, 0, null), Arguments.of(1, -1, null),
                Arguments.of(1, 101, null), Arguments.of(1, Integer.MAX_VALUE, null),
                Arguments.of(1, 10, 0L), Arguments.of(1, 10, -1L));
    }

    /** 空页不应触发一次无条件全表规格查询。 */
    @Test
    void returnsEmptyWithoutMapperWhenProductIdsEmpty() {
        assertTrue(skus.findByProductIds(List.of()).isEmpty());
        verifyNoInteractions(productMapper, skuMapper);
    }

    /** 任何坏成员令整次请求失败，不悄悄过滤后返回部分规格。 */
    @ParameterizedTest
    @MethodSource("invalidProductIds")
    void rejectsNullCollectionOrInvalidMemberBeforeMapper(Collection<Long> ids) {
        BizException error = assertThrows(BizException.class, () -> skus.findByProductIds(ids));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
        verifyNoInteractions(productMapper, skuMapper);
    }

    private static Stream<Arguments> invalidProductIds() {
        return Stream.of(Arguments.of((Object) null), Arguments.of(Arrays.asList(10L, null)),
                Arguments.of(List.of(10L, 0L)), Arguments.of(List.of(10L, -1L)));
    }

    /** 多个商品只发一次selectList，IN参数去重、全部绑定；不附加启用/库存过滤。 */
    @Test
    void batchesDistinctIdsInOneBoundQueryWithoutFilteringDisabledSku() {
        SkuPO disabled = row();
        when(skuMapper.selectList(any())).thenAnswer(invocation -> {
            LambdaQueryWrapper<SkuPO> query = invocation.getArgument(0);
            String sql = query.getSqlSegment();
            assertTrue(sql.contains("product_id IN"));
            assertTrue(sql.contains("ORDER BY product_id ASC,id ASC"));
            assertFalse(sql.contains("status"));
            assertFalse(sql.contains("stock"));
            assertEquals(2, query.getParamNameValuePairs().size());
            assertTrue(query.getParamNameValuePairs().containsValue(10L));
            assertTrue(query.getParamNameValuePairs().containsValue(20L));
            return List.of(disabled);
        });
        var result = skus.findByProductIds(List.of(20L, 10L, 20L));
        assertEquals(1, result.size());
        assertEquals(30L, result.getFirst().getId());
        assertEquals(10L, result.getFirst().getProductId());
        assertEquals(0, result.getFirst().getStatus().getCode());
        assertEquals(0L, result.getFirst().getPrice().getValue());
        assertEquals(0, result.getFirst().getStock().getValue());
        verify(skuMapper).selectList(any());
        verifyNoMoreInteractions(skuMapper);
        verifyNoInteractions(productMapper);
    }

    /** 存储故障不可变成空规格列表，避免将数据库故障伪装成合法无数据。 */
    @Test
    void propagatesDatabaseFailureWithoutPartialResult() {
        DataAccessResourceFailureException failure = new DataAccessResourceFailureException("测试数据库不可用");
        when(skuMapper.selectList(any())).thenThrow(failure);
        assertSame(failure, assertThrows(DataAccessResourceFailureException.class,
                () -> skus.findByProductIds(List.of(10L, 20L))));
        verify(skuMapper).selectList(any());
        verifyNoMoreInteractions(skuMapper);
    }

    /** 仍复用真实转换器的严格状态校验，不在批量查询时跳过脏记录。 */
    @Test
    void rejectsCorruptStoredSkuInsteadOfDroppingIt() {
        SkuPO invalid = row();
        invalid.setStatus(2);
        when(skuMapper.selectList(any())).thenReturn(List.of(row(), invalid));
        BizException error = assertThrows(BizException.class, () -> skus.findByProductIds(List.of(10L)));
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }

    /** 最小合法禁用存储行，零价/零库存也必须出现在批量结果里。 */
    private SkuPO row() {
        SkuPO po = new SkuPO();
        po.setId(30L);
        po.setProductId(10L);
        po.setStatus(0);
        po.setPrice(0L);
        po.setStock(0);
        return po;
    }
}
