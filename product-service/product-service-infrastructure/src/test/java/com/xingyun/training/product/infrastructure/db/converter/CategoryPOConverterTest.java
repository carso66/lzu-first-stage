package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CategoryPOConverterTest {

    private final CategoryPOConverter converter = CategoryPOConverter.INSTANCE;

    @Test
    void shouldWriteCategoryFieldsAndStatusCode() {
        // Arrange：设置不同的数字，以便发现 id、parentId 或其他字段映射错误。
        Category category = new Category();
        category.setId(3L);
        category.setParentId(2L);
        category.setName("T恤");
        category.setLevel(3);
        category.setSort(8);
        category.setStatus(CommonStatus.ENABLED);
        category.setCreatedAt(1000L);
        category.setUpdatedAt(2000L);
        category.setVersion(4);

        // Act：执行真实转换。
        CategoryPO po = converter.toPO(category);

        // Assert：直接检查数据库侧的值，尤其是枚举对应的数字。
        assertEquals(3L, po.getId());
        assertEquals(2L, po.getParentId());
        assertEquals("T恤", po.getName());
        assertEquals(3, po.getLevel());
        assertEquals(8, po.getSort());
        assertEquals(1, po.getStatus());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(4, po.getVersion());
        assertEquals(category, converter.toDomain(po));
    }

    @Test
    void shouldReadDisabledCategory() {
        CategoryPO po = new CategoryPO();
        po.setParentId(0L);
        po.setStatus(0);

        Category category = converter.toDomain(po);

        assertEquals(0L, category.getParentId());
        assertEquals(CommonStatus.DISABLED, category.getStatus());
        assertEquals(0, converter.toPO(category).getStatus());
    }

    @Test
    void shouldKeepMissingStatusNull() {
        CategoryPO po = converter.toPO(new Category());
        Category category = converter.toDomain(new CategoryPO());

        assertNull(po.getStatus());
        assertNull(category.getStatus());
    }

    @Test
    void shouldReturnNullForNullObjects() {
        assertNull(converter.toPO(null));
        assertNull(converter.toDomain(null));
    }
}
