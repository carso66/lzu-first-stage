package com.xingyun.training.product.infrastructure.db.repository;

import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：CategoryRepositoryImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
class CategoryRepositoryImplTest {

    private static final long CATEGORY_ID = 10L;
    private static final long PARENT_ID = 0L;
    private static final long CREATED_AT = 1700000000000L;
    private static final long UPDATED_AT = 1700000001000L;
    private static final int INITIAL_VERSION = 0;

    private final CategoryMapper categoryMapper = mock(CategoryMapper.class);
    private final CategoryRepositoryImpl repository = new CategoryRepositoryImpl(categoryMapper);

    private CategoryPO existingCategoryPO() {
        CategoryPO po = new CategoryPO();
        po.setId(CATEGORY_ID);
        po.setParentId(PARENT_ID);
        po.setName("服装");
        po.setLevel(1);
        po.setSort(1);
        po.setStatus(CommonStatusEnum.ENABLED.getCode());
        po.setCreatedAt(CREATED_AT);
        po.setUpdatedAt(UPDATED_AT);
        po.setVersion(INITIAL_VERSION);
        return po;
    }

    @Test
    void shouldFindCategoryById() {
        // Arrange
        when(categoryMapper.selectById(CATEGORY_ID)).thenReturn(existingCategoryPO());

        // Act
        Optional<Category> result = repository.findById(CATEGORY_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals("服装", result.get().getName());
        assertEquals(CommonStatusEnum.ENABLED, result.get().getStatus());
        verify(categoryMapper).selectById(CATEGORY_ID);
    }

    @Test
    void shouldReturnEmptyWhenFindByNullId() {
        // Arrange
        Long nullId = null;

        // Act
        Optional<Category> result = repository.findById(nullId);

        // Assert
        assertTrue(result.isEmpty());
        verifyNoInteractions(categoryMapper);
    }

    @Test
    void shouldFindAllOrderedCategories() {
        // Arrange
        CategoryPO po = existingCategoryPO();
        when(categoryMapper.selectList(any())).thenReturn(List.of(po));

        // Act
        List<Category> list = repository.findAll();

        // Assert
        assertEquals(1, list.size());
        assertEquals(CATEGORY_ID, list.get(0).getId());
        verify(categoryMapper).selectList(any());
    }

    @Test
    void shouldFindAllForUpdateOrderedCategories() {
        // Arrange
        CategoryPO po = existingCategoryPO();
        when(categoryMapper.selectList(any())).thenReturn(List.of(po));

        // Act
        List<Category> list = repository.findAllForUpdate();

        // Assert
        assertEquals(1, list.size());
        assertEquals(CATEGORY_ID, list.get(0).getId());
        verify(categoryMapper).selectList(any());
    }

    @Test
    void shouldSaveCategoryAndBackfillIdAndAuditFields() {
        // Arrange
        Category category = new Category();
        category.setParentId(PARENT_ID);
        category.setName("服装");
        category.setLevel(1);
        category.setSort(1);
        category.setStatus(CommonStatusEnum.ENABLED);

        doAnswer(invocation -> {
            CategoryPO po = invocation.getArgument(0);
            po.setId(CATEGORY_ID);
            return 1;
        }).when(categoryMapper).insert(any(CategoryPO.class));

        // Act
        Category saved = repository.save(category);

        // Assert
        assertEquals(CATEGORY_ID, saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());
        assertEquals(INITIAL_VERSION, saved.getVersion());
        verify(categoryMapper).insert(any(CategoryPO.class));
    }

    @Test
    void shouldThrowCategoryNameExistsWhenSaveHitsDuplicateKey() {
        // Arrange
        Category category = new Category();
        category.setParentId(PARENT_ID);
        category.setName("服装");
        when(categoryMapper.insert(any(CategoryPO.class)))
                .thenThrow(new DuplicateKeyException("wrapped",
                        new RuntimeException("Unique index violation: UK_CATEGORY_PARENT_NAME_INDEX")));

        // Act
        BizException ex = assertThrows(BizException.class, () -> repository.save(category));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NAME_EXISTS.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowConflictWhenSaveHitsOtherDuplicateKey() {
        // Arrange
        Category category = new Category();
        category.setParentId(PARENT_ID);
        category.setName("服装");
        when(categoryMapper.insert(any(CategoryPO.class)))
                .thenThrow(new DuplicateKeyException("uk_other_constraint"));

        // Act
        BizException ex = assertThrows(BizException.class, () -> repository.save(category));

        // Assert
        assertEquals(ProductServiceErrorCode.CONFLICT.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectSaveWhenIdAlreadyPresent() {
        // Arrange
        Category category = new Category();
        category.setId(CATEGORY_ID);

        // Act
        BizException ex = assertThrows(BizException.class, () -> repository.save(category));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
        verifyNoInteractions(categoryMapper);
    }

    @Test
    void shouldUpdateOnlyChangedFieldsAndLeaveUnchangedFieldsNull() {
        // Arrange
        when(categoryMapper.selectById(CATEGORY_ID)).thenReturn(existingCategoryPO());
        when(categoryMapper.update(any(CategoryPO.class), any())).thenReturn(1);

        // Act
        repository.update(CATEGORY_ID, cat -> {
            cat.setSort(5);
            cat.setStatus(CommonStatusEnum.DISABLED);
        });

        // Assert
        ArgumentCaptor<CategoryPO> captor = ArgumentCaptor.forClass(CategoryPO.class);
        verify(categoryMapper).update(captor.capture(), any());
        verify(categoryMapper, never()).updateById(any(CategoryPO.class));

        CategoryPO diff = captor.getValue();
        assertEquals(CATEGORY_ID, diff.getId());
        assertEquals(5, diff.getSort());
        assertEquals(CommonStatusEnum.DISABLED.getCode(), diff.getStatus());
        assertNotNull(diff.getUpdatedAt());
        assertNull(diff.getName());
        assertNull(diff.getParentId());
        assertNull(diff.getLevel());
    }

    @Test
    void shouldSkipUpdateWhenNoFieldsChanged() {
        // Arrange
        when(categoryMapper.selectById(CATEGORY_ID)).thenReturn(existingCategoryPO());

        // Act
        repository.update(CATEGORY_ID, cat -> cat.setName("服装"));

        // Assert
        verify(categoryMapper).selectById(CATEGORY_ID);
        verify(categoryMapper, never()).update(any(CategoryPO.class), any());
        verify(categoryMapper, never()).updateById(any(CategoryPO.class));
    }

    @Test
    void shouldThrowCategoryNotFoundWhenUpdateTargetMissing() {
        // Arrange
        when(categoryMapper.selectById(CATEGORY_ID)).thenReturn(null);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> repository.update(CATEGORY_ID, cat -> cat.setSort(2)));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
        verify(categoryMapper, never()).update(any(CategoryPO.class), any());
    }

    @Test
    void shouldThrowCategoryNameExistsWhenUpdateHitsDuplicateKey() {
        // Arrange
        when(categoryMapper.selectById(CATEGORY_ID)).thenReturn(existingCategoryPO());
        when(categoryMapper.update(any(CategoryPO.class), any()))
                .thenThrow(new DuplicateKeyException("uk_category_parent_name"));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> repository.update(CATEGORY_ID, cat -> cat.setName("重复名称")));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NAME_EXISTS.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowConflictWhenUpdateHitsOtherDuplicateKey() {
        // Arrange
        when(categoryMapper.selectById(CATEGORY_ID)).thenReturn(existingCategoryPO());
        when(categoryMapper.update(any(CategoryPO.class), any()))
                .thenThrow(new DuplicateKeyException("uk_other_constraint"));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> repository.update(CATEGORY_ID, cat -> cat.setName("重复名称")));

        // Assert
        assertEquals(ProductServiceErrorCode.CONFLICT.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowConflictWhenVersionedUpdateAffectsZeroRows() {
        // Arrange
        when(categoryMapper.selectById(CATEGORY_ID)).thenReturn(existingCategoryPO());
        when(categoryMapper.update(any(CategoryPO.class), any())).thenReturn(0);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> repository.update(CATEGORY_ID, cat -> cat.setSort(9)));

        // Assert
        assertEquals(ProductServiceErrorCode.CONFLICT.getCode(), ex.getCode());
    }

    @Test
    void shouldCheckExistsSiblingNameWithAndWithoutExcludeId() {
        // Arrange
        when(categoryMapper.selectCount(any())).thenReturn(1L, 0L);

        // Act
        boolean existsWithoutExclude = repository.existsSiblingName(PARENT_ID, "服装", null);
        boolean existsWithExclude = repository.existsSiblingName(PARENT_ID, "服装", CATEGORY_ID);

        // Assert
        assertTrue(existsWithoutExclude);
        assertFalse(existsWithExclude);
    }
}
