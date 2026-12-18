package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 类目领域门面单元测试：校验层级计算、重名、锁内成环拦截、单次 Consumer 调用与后代同步更新。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@ExtendWith(MockitoExtension.class)
class CategoryDomainFacadeImplTest {

    @Mock
    private CategoryRepository categoryRepository;

    private CategoryDomainFacadeImpl facade;

    @BeforeEach
    void setUp() {
        facade = new CategoryDomainFacadeImpl(categoryRepository);
    }

    @Test
    void createsRootAndChildCategoryWithCalculatedLevel() {
        // Arrange
        Category parent = buildCategory(1L, 0L, "服装", 1, CommonStatusEnum.ENABLED);
        Category child = buildCategory(null, 1L, "上衣", null, CommonStatusEnum.ENABLED);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(parent));
        when(categoryRepository.existsSiblingName(1L, "上衣", null)).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> {
            Category arg = inv.getArgument(0);
            arg.setId(2L);
            return arg;
        });

        // Act
        Category saved = facade.create(child);

        // Assert
        assertEquals(2L, saved.getId());
        assertEquals(2, saved.getLevel());
        assertEquals(0, saved.getSort());
        verify(categoryRepository).save(child);
    }

    @Test
    void rejectsCreateWhenParentDisabledOrSiblingDuplicate() {
        // Arrange
        Category disabledParent = buildCategory(1L, 0L, "服装", 1, CommonStatusEnum.DISABLED);
        Category childUnderDisabled = buildCategory(null, 1L, "上衣", null, CommonStatusEnum.ENABLED);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(disabledParent));

        Category duplicateRoot = buildCategory(null, 0L, "服装", null, CommonStatusEnum.ENABLED);
        when(categoryRepository.existsSiblingName(0L, "服装", null)).thenReturn(true);

        // Act
        BizException disabledEx = assertThrows(BizException.class, () -> facade.create(childUnderDisabled));
        BizException duplicateEx = assertThrows(BizException.class, () -> facade.create(duplicateRoot));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, disabledEx.getErrorCode());
        assertEquals(ProductServiceErrorCode.CATEGORY_NAME_EXISTS, duplicateEx.getErrorCode());
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void throwsCategoryNotFoundWhenMissing() {
        // Arrange
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.getById(99L));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    void rejectsCycleUnderLockWhenMovingUnderDescendant() {
        // Arrange
        Category root = buildCategory(1L, 0L, "服装", 1, CommonStatusEnum.ENABLED);
        Category mid = buildCategory(2L, 1L, "上衣", 2, CommonStatusEnum.ENABLED);
        Category leaf = buildCategory(3L, 2L, "T恤", 3, CommonStatusEnum.ENABLED);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(root));
        when(categoryRepository.findAllForUpdate()).thenReturn(List.of(root, mid, leaf));

        // Act
        BizException exception = assertThrows(BizException.class,
                () -> facade.update(1L, cat -> cat.setParentId(3L)));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE, exception.getErrorCode());
        verify(categoryRepository).findAllForUpdate();
        verify(categoryRepository, never()).findAll();
        verify(categoryRepository, never()).update(any(), any());
    }

    @Test
    void updatesNodeUnderLockInvokingChangesOnceAndShiftsDescendants() {
        // Arrange
        Category rootA = buildCategory(1L, 0L, "服装", 1, CommonStatusEnum.ENABLED);
        Category subB = buildCategory(2L, 1L, "上衣", 2, CommonStatusEnum.ENABLED);
        Category leafC = buildCategory(3L, 2L, "T恤", 3, CommonStatusEnum.ENABLED);
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(subB));
        when(categoryRepository.findAllForUpdate()).thenReturn(List.of(rootA, subB, leafC));
        when(categoryRepository.existsSiblingName(0L, "上衣", 2L)).thenReturn(false);
        AtomicInteger consumerInvocations = new AtomicInteger(0);

        // Act
        facade.update(2L, cat -> {
            consumerInvocations.incrementAndGet();
            cat.setParentId(0L);
        });

        // Assert
        verify(categoryRepository).findAllForUpdate();
        verify(categoryRepository, never()).findAll();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Consumer<Category>> subCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(categoryRepository).update(eq(2L), subCaptor.capture());
        Category subTarget = buildCategory(2L, 1L, "上衣", 2, CommonStatusEnum.ENABLED);
        subCaptor.getValue().accept(subTarget);
        assertEquals(1, consumerInvocations.get());
        assertEquals(0L, subTarget.getParentId());
        assertEquals(1, subTarget.getLevel());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Consumer<Category>> leafCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(categoryRepository).update(eq(3L), leafCaptor.capture());
        Category leafTarget = buildCategory(3L, 2L, "T恤", 3, CommonStatusEnum.ENABLED);
        leafCaptor.getValue().accept(leafTarget);
        assertEquals(2, leafTarget.getLevel());
    }

    @Test
    void updatesNonParentFieldsWithoutLockingAndInvokesChangesOnce() {
        // Arrange
        Category existing = buildCategory(2L, 1L, "上衣", 2, CommonStatusEnum.ENABLED);
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(existing));
        when(categoryRepository.existsSiblingName(1L, "上衣", 2L)).thenReturn(false);
        AtomicInteger consumerInvocations = new AtomicInteger(0);

        // Act
        facade.update(2L, cat -> {
            consumerInvocations.incrementAndGet();
            cat.setSort(8);
        });

        // Assert
        verify(categoryRepository, never()).findAllForUpdate();
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Consumer<Category>> captor = ArgumentCaptor.forClass(Consumer.class);
        verify(categoryRepository).update(eq(2L), captor.capture());
        Category target = buildCategory(2L, 1L, "上衣", 2, CommonStatusEnum.ENABLED);
        captor.getValue().accept(target);
        assertEquals(1, consumerInvocations.get());
        assertEquals(8, target.getSort());
    }

    private Category buildCategory(Long id, Long parentId, String name, Integer level, CommonStatusEnum status) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setName(name);
        category.setLevel(level);
        category.setSort(0);
        category.setStatus(status);
        return category;
    }
}
