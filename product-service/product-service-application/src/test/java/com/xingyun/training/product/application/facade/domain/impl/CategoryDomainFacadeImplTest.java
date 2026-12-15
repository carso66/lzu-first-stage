package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.common.enums.category.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：CategoryDomainFacadeImplTest，覆盖层级计算、改父防环与属性关系覆盖保存。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryDomainFacadeImplTest {

    private static final long ROOT = 0L;
    private static final long PARENT_ID = 2L;
    private static final long CATEGORY_ID = 3L;
    private static final long GRAND_CHILD_ID = 9L;
    private static final long MIDDLE_ID = 8L;
    private static final String NAME = "女装";

    private final CategoryRepository categoryRepository = mock(CategoryRepository.class);
    private final CategoryDomainFacadeImpl facade = new CategoryDomainFacadeImpl(categoryRepository);

    private static Category category(long id, long parentId, int level) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setLevel(level);
        category.setName(NAME);
        category.setStatus(CommonStatusEnum.ENABLED.getCode());
        return category;
    }

    private static Category newCategory(Long parentId) {
        Category category = new Category();
        category.setParentId(parentId);
        category.setName(NAME);
        return category;
    }

    private static CategoryAttribute relation(long attributeId) {
        CategoryAttribute attribute = new CategoryAttribute();
        attribute.setAttributeId(attributeId);
        return attribute;
    }

    @Test
    void createShouldCalculateLevelAndFillDefaults() {
        // Arrange
        when(categoryRepository.findById(PARENT_ID, false))
                .thenReturn(Optional.of(category(PARENT_ID, ROOT, 1)));
        when(categoryRepository.existsSiblingName(PARENT_ID, NAME, null)).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Category result = facade.create(newCategory(PARENT_ID));

        // Assert
        assertEquals(2, result.getLevel());
        assertEquals(CommonStatusEnum.ENABLED.getCode(), result.getStatus());
        assertEquals(0, result.getSort());
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void createShouldTreatNullParentAsTopLevel() {
        // Arrange
        when(categoryRepository.existsSiblingName(ROOT, NAME, null)).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Category result = facade.create(newCategory(null));

        // Assert
        assertEquals(1, result.getLevel());
        assertEquals(ROOT, result.getParentId());
        verify(categoryRepository, never()).findById(anyLong(), anyBoolean());
    }

    @Test
    void createShouldRejectDuplicateSiblingName() {
        // Arrange
        when(categoryRepository.findById(PARENT_ID, false))
                .thenReturn(Optional.of(category(PARENT_ID, ROOT, 1)));
        when(categoryRepository.existsSiblingName(PARENT_ID, NAME, null)).thenReturn(true);

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.create(newCategory(PARENT_ID)));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NAME_EXISTS.getCode(), ex.getCode());
        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void createShouldRejectMissingParent() {
        // Arrange
        when(categoryRepository.findById(PARENT_ID, false)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.create(newCategory(PARENT_ID)));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void createShouldRejectBlankName() {
        // Arrange
        Category input = new Category();
        input.setName("   ");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.create(input));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
        verifyNoInteractions(categoryRepository);
    }

    @Test
    void updateShouldThrowWhenCategoryMissing() {
        // Arrange
        when(categoryRepository.findById(CATEGORY_ID, false)).thenReturn(Optional.empty());
        Category input = new Category();
        input.setId(CATEGORY_ID);

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.update(input));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
        verify(categoryRepository, never()).update(anyLong(), any());
    }

    @Test
    void updateShouldRejectOwnDescendantAsParent() {
        // Arrange：3 是顶级，9 -> 8 -> 3；把 3 挂到 9 下必然成环
        when(categoryRepository.findById(CATEGORY_ID, false))
                .thenReturn(Optional.of(category(CATEGORY_ID, ROOT, 1)));
        when(categoryRepository.findById(GRAND_CHILD_ID, false))
                .thenReturn(Optional.of(category(GRAND_CHILD_ID, MIDDLE_ID, 3)));
        when(categoryRepository.findById(MIDDLE_ID, false))
                .thenReturn(Optional.of(category(MIDDLE_ID, CATEGORY_ID, 2)));
        Category input = new Category();
        input.setId(CATEGORY_ID);
        input.setParentId(GRAND_CHILD_ID);

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.update(input));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE.getCode(), ex.getCode());
        verify(categoryRepository, never()).update(anyLong(), any());
    }

    @Test
    void updateShouldRejectDuplicateSiblingName() {
        // Arrange
        when(categoryRepository.findById(CATEGORY_ID, false))
                .thenReturn(Optional.of(category(CATEGORY_ID, PARENT_ID, 2)));
        when(categoryRepository.findById(PARENT_ID, false))
                .thenReturn(Optional.of(category(PARENT_ID, ROOT, 1)));
        when(categoryRepository.existsSiblingName(PARENT_ID, "男装", CATEGORY_ID)).thenReturn(true);
        Category input = new Category();
        input.setId(CATEGORY_ID);
        input.setName("男装");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.update(input));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NAME_EXISTS.getCode(), ex.getCode());
        verify(categoryRepository, never()).update(anyLong(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void updateShouldRefreshLevelAndDelegateDiffUpdate() {
        // Arrange：把顶级类目 3 挂到 2 下，level 从 1 变 2；name 未传应保留原值
        Category existing = category(CATEGORY_ID, ROOT, 1);
        Category refreshed = category(CATEGORY_ID, PARENT_ID, 2);
        when(categoryRepository.findById(CATEGORY_ID, false))
                .thenReturn(Optional.of(existing), Optional.of(refreshed));
        when(categoryRepository.findById(PARENT_ID, false))
                .thenReturn(Optional.of(category(PARENT_ID, ROOT, 1)));
        when(categoryRepository.existsSiblingName(PARENT_ID, NAME, CATEGORY_ID)).thenReturn(false);
        Category input = new Category();
        input.setId(CATEGORY_ID);
        input.setParentId(PARENT_ID);

        // Act
        Category result = facade.update(input);

        // Assert
        assertSame(refreshed, result);
        ArgumentCaptor<Consumer<Category>> captor = ArgumentCaptor.forClass(Consumer.class);
        verify(categoryRepository).update(eq(CATEGORY_ID), captor.capture());
        Category target = new Category();
        target.setName("旧名");
        captor.getValue().accept(target);
        assertEquals(PARENT_ID, target.getParentId());
        assertEquals(NAME, target.getName());
        assertEquals(2, target.getLevel());
    }

    @Test
    void getByIdShouldPassAttributesSwitch() {
        // Arrange
        Category category = category(CATEGORY_ID, ROOT, 1);
        when(categoryRepository.findById(CATEGORY_ID, true)).thenReturn(Optional.of(category));

        // Act / Assert
        assertSame(category, facade.getById(CATEGORY_ID, true));
        verify(categoryRepository).findById(CATEGORY_ID, true);
    }

    @Test
    void getByIdShouldThrowWhenCategoryMissing() {
        // Arrange
        when(categoryRepository.findById(CATEGORY_ID, false)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.getById(CATEGORY_ID, false));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void listAllShouldNotLoadAttributes() {
        // Arrange
        when(categoryRepository.findAll(false)).thenReturn(List.of(category(CATEGORY_ID, ROOT, 1)));

        // Act / Assert
        assertEquals(1, facade.listAll().size());
        verify(categoryRepository).findAll(false);
    }

    @Test
    @SuppressWarnings("unchecked")
    void overwriteAttributesShouldSaveTargetsAndUnbindDiff() {
        // Arrange：原有 11、12；本次保留 12、新增 13 → 解绑 11
        Category current = category(CATEGORY_ID, ROOT, 1);
        current.setAttributes(new ArrayList<>(List.of(relation(11L), relation(12L))));
        when(categoryRepository.findById(CATEGORY_ID, true)).thenReturn(Optional.of(current));
        CategoryAttribute keep = relation(12L);
        CategoryAttribute added = relation(13L);
        added.setRequired(Boolean.TRUE);
        added.setSort(5);

        // Act
        facade.overwriteAttributes(CATEGORY_ID, List.of(keep, added));

        // Assert
        ArgumentCaptor<List<CategoryAttribute>> captor = ArgumentCaptor.forClass(List.class);
        verify(categoryRepository).saveAttributes(captor.capture());
        List<CategoryAttribute> saved = captor.getValue();
        assertEquals(2, saved.size());
        assertEquals(CATEGORY_ID, saved.get(0).getCategoryId());
        assertEquals(Boolean.FALSE, saved.get(0).getRequired());
        assertEquals(0, saved.get(0).getSort());
        assertEquals(Boolean.TRUE, saved.get(1).getRequired());
        assertEquals(5, saved.get(1).getSort());
        verify(categoryRepository).removeAttributes(CATEGORY_ID, List.of(11L));
    }

    @Test
    void overwriteAttributesShouldUnbindAllWhenRequestIsEmpty() {
        // Arrange
        Category current = category(CATEGORY_ID, ROOT, 1);
        current.setAttributes(new ArrayList<>(List.of(relation(11L), relation(12L))));
        when(categoryRepository.findById(CATEGORY_ID, true)).thenReturn(Optional.of(current));

        // Act
        facade.overwriteAttributes(CATEGORY_ID, List.of());

        // Assert
        verify(categoryRepository, never()).saveAttributes(anyList());
        verify(categoryRepository).removeAttributes(CATEGORY_ID, List.of(11L, 12L));
    }

    @Test
    void overwriteAttributesShouldRejectDuplicateAttributeIds() {
        // Arrange
        Category current = category(CATEGORY_ID, ROOT, 1);
        when(categoryRepository.findById(CATEGORY_ID, true)).thenReturn(Optional.of(current));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.overwriteAttributes(CATEGORY_ID, List.of(relation(11L), relation(11L))));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
        verify(categoryRepository, never()).saveAttributes(anyList());
    }

    @Test
    void overwriteAttributesShouldThrowWhenCategoryMissing() {
        // Arrange
        when(categoryRepository.findById(CATEGORY_ID, true)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.overwriteAttributes(CATEGORY_ID, List.of()));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
    }
}
