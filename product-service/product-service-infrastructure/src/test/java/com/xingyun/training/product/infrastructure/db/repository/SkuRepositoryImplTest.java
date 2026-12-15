package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：SkuRepositoryImpl 条件更新的影响行数判定。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class SkuRepositoryImplTest {

    private final SkuMapper skuMapper = mock(SkuMapper.class);
    private final SkuRepositoryImpl repository = new SkuRepositoryImpl(skuMapper);

    /**
     * Lambda 更新表达式依赖 MyBatis-Plus 的字段缓存，纯单测环境需要手动初始化一次。
     */
    @BeforeAll
    static void initTableInfoCache() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), SkuPO.class);
    }

    @Test
    void deductStockReturnsTrueWhenOneRowUpdated() {
        // Arrange
        when(skuMapper.update(isNull(), any())).thenReturn(1);

        // Act
        boolean deducted = repository.deductStock(11L, 1);

        // Assert
        assertTrue(deducted);
        verify(skuMapper).update(isNull(), any());
    }

    @Test
    void deductStockReturnsFalseWhenNoRowUpdated() {
        // Arrange
        when(skuMapper.update(isNull(), any())).thenReturn(0);

        // Act
        boolean deducted = repository.deductStock(11L, 1);

        // Assert
        assertFalse(deducted);
    }

    @Test
    void findByIdMapsPriceAndStock() {
        // Arrange
        SkuPO po = new SkuPO();
        po.setId(11L);
        po.setProductId(3L);
        po.setPrice(9900L);
        po.setStock(1);
        po.setStatus(1);
        when(skuMapper.selectById(11L)).thenReturn(po);

        // Act
        Sku sku = repository.findById(11L).orElseThrow();

        // Assert
        assertEquals(9900L, sku.getPrice().getValue());
        assertEquals(1, sku.getStock().getValue());
    }
}
