package com.xingyun.training.product.infrastructure.db.repository;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryAttributePO;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryAttributeMapper;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：CategoryRepositoryImpl 的局部更新 diff 与属性关系覆盖保存。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryRepositoryImplTest {

    private final CategoryMapper categoryMapper = mock(CategoryMapper.class);
    private final CategoryAttributeMapper categoryAttributeMapper = mock(CategoryAttributeMapper.class);
    private final CategoryRepositoryImpl repository = new CategoryRepositoryImpl(categoryMapper, categoryAttributeMapper);

    @Test
    void updateOnlyWritesChangedField() {
        // Arrange
        CategoryPO before = new CategoryPO();
        before.setId(3L);
        before.setParentId(0L);
        before.setName("服装");
        before.setLevel(1);
        before.setSort(0);
        before.setStatus(1);
        when(categoryMapper.selectById(3L)).thenReturn(before);

        // Act
        repository.update(3L, category -> category.setName("服饰"));

        // Assert
        ArgumentCaptor<CategoryPO> captor = ArgumentCaptor.forClass(CategoryPO.class);
        verify(categoryMapper).updateById(captor.capture());
        CategoryPO updated = captor.getValue();
        assertEquals("服饰", updated.getName());
        assertNull(updated.getParentId());
        assertNull(updated.getLevel());
        assertNotNull(updated.getUpdatedAt());
    }

    @Test
    void updateSkipsSqlWhenNothingChanged() {
        // Arrange
        CategoryPO before = new CategoryPO();
        before.setId(3L);
        before.setName("服装");
        when(categoryMapper.selectById(3L)).thenReturn(before);

        // Act
        repository.update(3L, category -> { });

        // Assert
        verify(categoryMapper, never()).updateById(any(CategoryPO.class));
    }

    @Test
    void updateThrowsWhenCategoryMissing() {
        // Arrange
        when(categoryMapper.selectById(99L)).thenReturn(null);

        // Act
        BizException exception = assertThrows(BizException.class,
                () -> repository.update(99L, category -> category.setName("x")));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), exception.getCode());
    }

    @Test
    void saveAttributesInsertsWhenRelationNotExists() {
        // Arrange
        when(categoryAttributeMapper.selectList(any())).thenReturn(List.of());
        CategoryAttribute attribute = new CategoryAttribute();
        attribute.setCategoryId(2L);
        attribute.setAttributeId(9L);
        attribute.setRequired(Boolean.TRUE);
        attribute.setSort(1);

        // Act
        repository.saveAttributes(List.of(attribute));

        // Assert
        verify(categoryAttributeMapper).insert(any(CategoryAttributePO.class));
        verify(categoryAttributeMapper, never()).updateById(any(CategoryAttributePO.class));
    }

    @Test
    void saveAttributesUpdatesWhenRelationExists() {
        // Arrange
        CategoryAttributePO existing = new CategoryAttributePO();
        existing.setId(77L);
        existing.setCategoryId(2L);
        existing.setAttributeId(9L);
        when(categoryAttributeMapper.selectList(any())).thenReturn(List.of(existing));
        CategoryAttribute attribute = new CategoryAttribute();
        attribute.setCategoryId(2L);
        attribute.setAttributeId(9L);
        attribute.setRequired(Boolean.FALSE);
        attribute.setSort(3);

        // Act
        repository.saveAttributes(List.of(attribute));

        // Assert
        ArgumentCaptor<CategoryAttributePO> captor = ArgumentCaptor.forClass(CategoryAttributePO.class);
        verify(categoryAttributeMapper).updateById(captor.capture());
        assertEquals(77L, captor.getValue().getId());
        assertEquals(0, captor.getValue().getRequiredFlag());
        assertEquals(3, captor.getValue().getSort());
        verify(categoryAttributeMapper, never()).insert(any(CategoryAttributePO.class));
    }

    @Test
    void removeAttributesSkipsSqlWhenIdsEmpty() {
        // Act
        repository.removeAttributes(2L, List.of());

        // Assert
        verify(categoryAttributeMapper, never()).delete(any());
    }

    @Test
    void findByIdWithoutAttributesKeepsEmptyList() {
        // Arrange
        CategoryPO po = new CategoryPO();
        po.setId(1L);
        po.setName("服装");
        when(categoryMapper.selectById(1L)).thenReturn(po);

        // Act
        Category category = repository.findById(1L, false).orElseThrow();

        // Assert
        assertEquals("服装", category.getName());
        assertNotNull(category.getAttributes());
        assertTrue(category.getAttributes().isEmpty());
        verify(categoryAttributeMapper, never()).selectList(any());
    }

    @Test
    void findByIdWithAttributesLoadsRelations() {
        // Arrange
        CategoryPO po = new CategoryPO();
        po.setId(1L);
        po.setName("T恤");
        when(categoryMapper.selectById(1L)).thenReturn(po);
        CategoryAttributePO relation = new CategoryAttributePO();
        relation.setId(55L);
        relation.setCategoryId(1L);
        relation.setAttributeId(9L);
        relation.setRequiredFlag(1);
        relation.setSort(2);
        relation.setCreatedAt(1000L);
        relation.setUpdatedAt(2000L);
        relation.setVersion(3);
        when(categoryAttributeMapper.selectList(any())).thenReturn(List.of(relation));

        // Act
        Category category = repository.findById(1L, true).orElseThrow();

        // Assert：关系对象必须逐字段完整，不能只带 categoryId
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
    void findAllWithAttributesBatchesRelations() {
        // Arrange
        CategoryPO first = new CategoryPO();
        first.setId(1L);
        first.setName("服装");
        CategoryPO second = new CategoryPO();
        second.setId(2L);
        second.setName("上衣");
        when(categoryMapper.selectList(any())).thenReturn(List.of(first, second));
        CategoryAttributePO relation = new CategoryAttributePO();
        relation.setId(77L);
        relation.setCategoryId(2L);
        relation.setAttributeId(9L);
        relation.setRequiredFlag(0);
        relation.setSort(4);
        when(categoryAttributeMapper.selectList(any())).thenReturn(List.of(relation));

        // Act
        List<Category> categories = repository.findAll(true);

        // Assert：未挂属性的类目为空集合（非 null），挂了的要完整还原
        assertEquals(2, categories.size());
        assertNotNull(categories.get(0).getAttributes());
        assertTrue(categories.get(0).getAttributes().isEmpty());
        CategoryAttribute bound = categories.get(1).getAttributes().get(0);
        assertEquals(77L, bound.getId());
        assertEquals(2L, bound.getCategoryId());
        assertEquals(9L, bound.getAttributeId());
        assertEquals(Boolean.FALSE, bound.getRequired());
        assertEquals(4, bound.getSort());
        verify(categoryAttributeMapper).selectList(any());
    }

    @Test
    void existsSiblingNameUsesExcludeId() {
        // Arrange
        when(categoryMapper.selectCount(any())).thenReturn(1L);

        // Act
        boolean exists = repository.existsSiblingName(0L, "服装", 5L);

        // Assert
        assertEquals(true, exists);
    }
    @Test
    void saveAttributesBackfillsInsertedRelation() {
        // Arrange
        when(categoryAttributeMapper.selectList(any())).thenReturn(List.of());
        doAnswer(invocation -> {
            CategoryAttributePO po = invocation.getArgument(0);
            po.setId(55L);
            return 1;
        }).when(categoryAttributeMapper).insert(any(CategoryAttributePO.class));
        CategoryAttribute attribute = new CategoryAttribute();
        attribute.setCategoryId(2L);
        attribute.setAttributeId(9L);
        attribute.setRequired(Boolean.TRUE);
        attribute.setSort(1);

        // Act
        repository.saveAttributes(List.of(attribute));

        // Assert：落库后领域对象必须拿回主键与审计字段，其余字段不受影响
        assertEquals(55L, attribute.getId());
        assertEquals(2L, attribute.getCategoryId());
        assertEquals(9L, attribute.getAttributeId());
        assertEquals(Boolean.TRUE, attribute.getRequired());
        assertEquals(1, attribute.getSort());
        assertNotNull(attribute.getCreatedAt());
        assertNotNull(attribute.getUpdatedAt());
        assertEquals(0, attribute.getVersion());
    }

    @Test
    void saveAttributesBackfillsUpdatedRelation() {
        // Arrange
        CategoryAttributePO existing = new CategoryAttributePO();
        existing.setId(77L);
        existing.setCategoryId(2L);
        existing.setAttributeId(9L);
        existing.setCreatedAt(1000L);
        existing.setVersion(5);
        when(categoryAttributeMapper.selectList(any())).thenReturn(List.of(existing));
        CategoryAttribute attribute = new CategoryAttribute();
        attribute.setCategoryId(2L);
        attribute.setAttributeId(9L);
        attribute.setRequired(Boolean.FALSE);
        attribute.setSort(3);

        // Act
        repository.saveAttributes(List.of(attribute));

        // Assert
        assertEquals(77L, attribute.getId());
        assertEquals(1000L, attribute.getCreatedAt());
        assertNotNull(attribute.getUpdatedAt());
        assertEquals(5, attribute.getVersion());
        assertEquals(Boolean.FALSE, attribute.getRequired());
        assertEquals(3, attribute.getSort());
    }
}