package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.enums.category.CommonStatusEnum;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：CategoryPOConverter 双向转换与 null 分支。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryPOConverterTest {

    @Test
    void toDomainMapsAllFields() {
        // Arrange
        CategoryPO po = new CategoryPO();
        po.setId(3L);
        po.setParentId(1L);
        po.setName("上衣");
        po.setLevel(2);
        po.setSort(5);
        po.setStatus(CommonStatusEnum.ENABLED.getCode());

        // Act
        Category category = CategoryPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertEquals(3L, category.getId());
        assertEquals(1L, category.getParentId());
        assertEquals("上衣", category.getName());
        assertEquals(2, category.getLevel());
        assertEquals(5, category.getSort());
        assertEquals(CommonStatusEnum.ENABLED.getCode(), category.getStatus());
    }

    @Test
    void toPOReturnsNullWhenDomainIsNull() {
        // Act & Assert
        assertNull(CategoryPOConverter.INSTANCE.toPO(null));
        assertNull(CategoryPOConverter.INSTANCE.toDomain(null));
    }

    @Test
    void toDOMainKeepsNullStatusAsNull() {
        // Arrange
        CategoryPO po = new CategoryPO();
        po.setName("服装");

        // Act
        Category category = CategoryPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertNotNull(category);
        assertNull(category.getStatus());
    }
}
