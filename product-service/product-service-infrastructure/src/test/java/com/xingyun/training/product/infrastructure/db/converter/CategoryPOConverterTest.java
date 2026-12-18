package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 验证类目领域对象与持久化对象的实际转换结果。 */
class CategoryPOConverterTest {

    private final CategoryPOConverter converter = CategoryPOConverter.INSTANCE;

    @Test
    void toPOCopiesCategoryAndConvertsEnabledStatus() {
        // Arrange
        Category category = new Category();
        category.setId(8L);
        category.setParentId(5L);
        category.setName("短袖");
        category.setLevel(2);
        category.setSort(4);
        category.setStatus(CommonStatus.ENABLED);
        category.setCreatedAt(1000L);
        category.setUpdatedAt(2000L);
        category.setVersion(3);

        // Act
        CategoryPO po = converter.toPO(category);

        // Assert
        assertEquals(8L, po.getId());
        assertEquals(5L, po.getParentId());
        assertEquals("短袖", po.getName());
        assertEquals(2, po.getLevel());
        assertEquals(4, po.getSort());
        assertEquals(1, po.getStatus());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(3, po.getVersion());
    }

    @Test
    void toDomainCopiesPOAndConvertsDisabledStatus() {
        // Arrange
        CategoryPO po = new CategoryPO();
        po.setId(5L);
        po.setParentId(0L);
        po.setName("上衣");
        po.setLevel(1);
        po.setSort(2);
        po.setStatus(0);
        po.setCreatedAt(3000L);
        po.setUpdatedAt(4000L);
        po.setVersion(4);

        // Act
        Category category = converter.toDomain(po);

        // Assert
        assertEquals(5L, category.getId());
        assertEquals(0L, category.getParentId());
        assertEquals("上衣", category.getName());
        assertEquals(1, category.getLevel());
        assertEquals(2, category.getSort());
        assertEquals(CommonStatus.DISABLED, category.getStatus());
        assertEquals(3000L, category.getCreatedAt());
        assertEquals(4000L, category.getUpdatedAt());
        assertEquals(4, category.getVersion());
    }

    @Test
    void preservesNullObjects() {
        // Arrange
        Category category = null;
        CategoryPO po = null;

        // Act
        CategoryPO convertedPO = converter.toPO(category);
        Category convertedCategory = converter.toDomain(po);

        // Assert
        assertNull(convertedPO);
        assertNull(convertedCategory);
    }

    @Test
    void preservesNullStatuses() {
        // Arrange
        Category category = new Category();
        CategoryPO po = new CategoryPO();

        // Act
        CategoryPO convertedPO = converter.toPO(category);
        Category convertedCategory = converter.toDomain(po);

        // Assert
        assertNull(convertedPO.getStatus());
        assertNull(convertedCategory.getStatus());
    }

    @Test
    void rejectsUnknownStatusCodeFromDatabase() {
        // Arrange
        CategoryPO po = new CategoryPO();
        po.setStatus(2);

        // Act
        BizException error = assertThrows(BizException.class, () -> converter.toDomain(po));

        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
    }
}
