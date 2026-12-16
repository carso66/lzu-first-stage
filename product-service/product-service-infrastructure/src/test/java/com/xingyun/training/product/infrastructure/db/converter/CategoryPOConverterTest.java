package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 类目 PO 转换测试：状态枚举 <-> 整数。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryPOConverterTest {

    @Test
    void roundTripsStatusBetweenEnumAndInteger() {
        // Arrange
        Category category = new Category();
        category.setId(1L);
        category.setParentId(0L);
        category.setName("服装");
        category.setLevel(1);
        category.setSort(0);
        category.setStatus(CommonStatus.ENABLED);

        // Act
        CategoryPO po = CategoryPOConverter.INSTANCE.toPO(category);

        // Assert
        assertEquals(1, po.getStatus());
        assertEquals("服装", po.getName());

        // Act round-trip
        Category back = CategoryPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertEquals(CommonStatus.ENABLED, back.getStatus());
    }
}
