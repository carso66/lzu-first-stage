package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.enums.category.CommonStatusEnum;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryAttributePO;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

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
    @Test
    void assemblyKeepsEveryFieldOfRelations() {
        // Arrange
        CategoryPO po = new CategoryPO();
        po.setId(1L);
        po.setName("T恤");
        CategoryAttributePO relation = new CategoryAttributePO();
        relation.setId(55L);
        relation.setCategoryId(1L);
        relation.setAttributeId(9L);
        relation.setRequiredFlag(1);
        relation.setSort(2);
        relation.setCreatedAt(1000L);
        relation.setUpdatedAt(2000L);
        relation.setVersion(3);

        // Act
        Category category = CategoryPOConverter.INSTANCE.toDomain(po, List.of(relation));

        // Assert
        assertEquals(1, category.getAttributes().size());
        CategoryAttribute attribute = category.getAttributes().get(0);
        assertEquals(55L, attribute.getId());
        assertEquals(1L, attribute.getCategoryId());
        assertEquals(9L, attribute.getAttributeId());
        assertEquals(Boolean.TRUE, attribute.getRequired());
        assertEquals(2, attribute.getSort());
        assertEquals(1000L, attribute.getCreatedAt());
        assertEquals(2000L, attribute.getUpdatedAt());
        assertEquals(3, attribute.getVersion());
    }

    @Test
    void assemblyWithoutRelationsKeepsEmptyList() {
        // Arrange
        CategoryPO po = new CategoryPO();
        po.setId(1L);

        // Act
        Category category = CategoryPOConverter.INSTANCE.toDomain(po, null);

        // Assert
        assertNotNull(category.getAttributes());
        assertTrue(category.getAttributes().isEmpty());
    }

    @Test
    void batchAssemblyGroupsRelationsByCategory() {
        // Arrange
        CategoryPO first = new CategoryPO();
        first.setId(1L);
        first.setName("服装");
        CategoryPO second = new CategoryPO();
        second.setId(2L);
        second.setName("上衣");
        CategoryAttributePO relationOfSecond = new CategoryAttributePO();
        relationOfSecond.setId(77L);
        relationOfSecond.setCategoryId(2L);
        relationOfSecond.setAttributeId(9L);
        relationOfSecond.setRequiredFlag(0);

        // Act
        List<Category> categories = CategoryPOConverter.INSTANCE.toDomainList(
                List.of(first, second), List.of(relationOfSecond));

        // Assert
        assertEquals(2, categories.size());
        assertTrue(categories.get(0).getAttributes().isEmpty());
        assertEquals(1, categories.get(1).getAttributes().size());
        assertEquals(9L, categories.get(1).getAttributes().get(0).getAttributeId());
    }
}