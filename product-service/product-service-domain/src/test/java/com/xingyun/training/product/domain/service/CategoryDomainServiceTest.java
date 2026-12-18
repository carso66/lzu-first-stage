package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：CategoryDomainServiceTest。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
class CategoryDomainServiceTest {

    private Category category(Long id, Long parentId, CommonStatusEnum status) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setName("类目-" + id);
        category.setStatus(status);
        return category;
    }

    @Test
    void assertParentEnabledPassesWhenEnabled() {
        // Arrange
        Category parent = category(1L, 0L, CommonStatusEnum.ENABLED);

        // Act & Assert
        assertDoesNotThrow(() -> CategoryDomainService.assertParentEnabled(parent));
    }

    @Test
    void assertParentEnabledRejectsNullParent() {
        // Arrange
        Category parent = null;

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertParentEnabled(parent));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, ex.getErrorCode());
    }

    @Test
    void assertParentEnabledRejectsDisabledParent() {
        // Arrange
        Category parent = category(1L, 0L, CommonStatusEnum.DISABLED);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertParentEnabled(parent));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, ex.getErrorCode());
    }

    @Test
    void assertParentEnabledRejectsNullStatus() {
        // Arrange
        Category parent = category(1L, 0L, null);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertParentEnabled(parent));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, ex.getErrorCode());
    }

    @Test
    void assertNameAvailablePassesWhenNotExists() {
        // Arrange
        boolean nameExists = false;

        // Act & Assert
        assertDoesNotThrow(() -> CategoryDomainService.assertNameAvailable(nameExists));
    }

    @Test
    void assertNameAvailableRejectsDuplicateName() {
        // Arrange
        boolean nameExists = true;

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNameAvailable(nameExists));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NAME_EXISTS, ex.getErrorCode());
    }

    @Test
    void assertNoCyclePassesForRootParent() {
        // Arrange
        Long categoryId = 1L;
        Long parentId = 0L;

        // Act & Assert
        assertDoesNotThrow(() -> CategoryDomainService.assertNoCycle(categoryId, parentId, Map.of()));
    }

    @Test
    void assertNoCyclePassesForValidHierarchy() {
        // Arrange
        Map<Long, Category> categories = new HashMap<>();
        categories.put(1L, category(1L, 0L, CommonStatusEnum.ENABLED));
        categories.put(2L, category(2L, 1L, CommonStatusEnum.ENABLED));
        categories.put(3L, category(3L, 2L, CommonStatusEnum.ENABLED));

        // Act & Assert
        assertDoesNotThrow(() -> CategoryDomainService.assertNoCycle(4L, 3L, categories));
        assertDoesNotThrow(() -> CategoryDomainService.assertNoCycle(null, 3L, categories));
    }

    @Test
    void assertNoCycleRejectsNullParentId() {
        // Arrange
        Map<Long, Category> categories = Map.of();

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNoCycle(1L, null, categories));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, ex.getErrorCode());
    }

    @Test
    void assertNoCycleRejectsSelfReference() {
        // Arrange
        Map<Long, Category> categories = Map.of(1L, category(1L, 0L, CommonStatusEnum.ENABLED));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNoCycle(1L, 1L, categories));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE, ex.getErrorCode());
    }

    @Test
    void assertNoCycleRejectsDescendantAsParent() {
        // Arrange
        Map<Long, Category> categories = new HashMap<>();
        categories.put(1L, category(1L, 0L, CommonStatusEnum.ENABLED));
        categories.put(2L, category(2L, 1L, CommonStatusEnum.ENABLED));
        categories.put(3L, category(3L, 2L, CommonStatusEnum.ENABLED));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNoCycle(1L, 3L, categories));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE, ex.getErrorCode());
    }

    @Test
    void assertNoCycleRejectsExistingCycleInAncestorChain() {
        // Arrange
        Map<Long, Category> categories = new HashMap<>();
        categories.put(1L, category(1L, 0L, CommonStatusEnum.ENABLED));
        categories.put(2L, category(2L, 3L, CommonStatusEnum.ENABLED));
        categories.put(3L, category(3L, 2L, CommonStatusEnum.ENABLED));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNoCycle(1L, 2L, categories));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE, ex.getErrorCode());
    }

    @Test
    void assertNoCycleRejectsMissingParentOrNullMap() {
        // Arrange
        Map<Long, Category> categories = Map.of(2L, category(2L, 99L, CommonStatusEnum.ENABLED));

        // Act
        BizException missingDirect = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNoCycle(1L, 88L, categories));
        BizException missingAncestor = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNoCycle(1L, 2L, categories));
        BizException nullMap = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNoCycle(1L, 2L, null));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND, missingDirect.getErrorCode());
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND, missingAncestor.getErrorCode());
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND, nullMap.getErrorCode());
    }

    @Test
    void assertNoCycleRejectsBrokenNullParentIdInChain() {
        // Arrange
        Map<Long, Category> categories = Map.of(2L, category(2L, null, CommonStatusEnum.ENABLED));

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNoCycle(1L, 2L, categories));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND, ex.getErrorCode());
    }
}
