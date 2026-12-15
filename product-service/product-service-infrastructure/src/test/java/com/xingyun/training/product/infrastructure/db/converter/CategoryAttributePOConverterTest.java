package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.infrastructure.db.entity.CategoryAttributePO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 单元测试：CategoryAttributePOConverter 的布尔与 tinyint 互转。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryAttributePOConverterTest {

    @Test
    void toPOMapsRequiredToFlag() {
        // Arrange
        CategoryAttribute attribute = new CategoryAttribute();
        attribute.setCategoryId(2L);
        attribute.setAttributeId(9L);
        attribute.setRequired(Boolean.TRUE);
        attribute.setSort(1);

        // Act
        CategoryAttributePO po = CategoryAttributePOConverter.INSTANCE.toPO(attribute);

        // Assert
        assertEquals(2L, po.getCategoryId());
        assertEquals(9L, po.getAttributeId());
        assertEquals(1, po.getRequiredFlag());
        assertEquals(1, po.getSort());
    }

    @Test
    void toDomainTreatsNullFlagAsNotRequired() {
        // Arrange
        CategoryAttributePO po = new CategoryAttributePO();
        po.setAttributeId(9L);

        // Act
        CategoryAttribute attribute = CategoryAttributePOConverter.INSTANCE.toDomain(po);

        // Assert
        assertFalse(attribute.getRequired());
    }

    @Test
    void flagsConvertBothWays() {
        // Act & Assert
        assertEquals(0, CategoryAttributePOConverter.INSTANCE.toRequiredFlag(null));
        assertEquals(1, CategoryAttributePOConverter.INSTANCE.toRequiredFlag(true));
        assertTrue(CategoryAttributePOConverter.INSTANCE.toRequired(1));
        assertFalse(CategoryAttributePOConverter.INSTANCE.toRequired(0));
        assertNull(CategoryAttributePOConverter.INSTANCE.toPO(null));
        assertNull(CategoryAttributePOConverter.INSTANCE.toDomain(null));
    }
}
