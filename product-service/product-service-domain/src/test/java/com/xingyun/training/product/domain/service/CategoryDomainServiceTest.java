package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 类目领域服务测试：创建、局部修改与防成环。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryDomainServiceTest {

    private Category node(Long id, Long parentId) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setName("c" + id);
        return category;
    }

    private Map<Long, Category> nodes() {
        return Map.of(
                10L, node(10L, 0L),
                20L, node(20L, 10L),
                30L, node(30L, 20L),
                40L, node(40L, 0L));
    }

    @Test
    void createRootCategoryWithDefaults() {
        // Act
        Category category = CategoryDomainService.create(" 服装 ", null, null);

        // Assert
        assertEquals("服装", category.getName());
        assertEquals(0L, category.getParentId());
        assertEquals(1, category.getLevel());
        assertEquals(0, category.getSort());
        assertEquals(CommonStatus.ENABLED, category.getStatus());
    }

    @Test
    void createChildCategoryWithSpecifiedSort() {
        // Arrange
        Category parent = new Category();
        parent.setId(20L);
        parent.setLevel(2);
        parent.setStatus(CommonStatus.ENABLED);

        // Act
        Category category = CategoryDomainService.create("T恤", parent, 5);

        // Assert
        assertEquals(20L, category.getParentId());
        assertEquals(3, category.getLevel());
        assertEquals(5, category.getSort());
        assertEquals(CommonStatus.ENABLED, category.getStatus());
    }

    @Test
    void createChildRejectsDisabledParent() {
        // Arrange
        Category parent = new Category();
        parent.setId(20L);
        parent.setLevel(2);
        parent.setStatus(CommonStatus.DISABLED);

        // Act + Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> CategoryDomainService.create("T恤", parent, 5)).getCode());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void createRejectsBlankName(String name) {
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> CategoryDomainService.create(name, null, null)).getCode());
    }

    @Test
    void updateBasicInfoChangesProvidedFieldsOnly() {
        // Arrange
        Category category = existingCategory();

        // Act
        CategoryDomainService.updateBasicInfo(category, " 新上衣 ", 0, CommonStatus.ENABLED);

        // Assert
        assertEquals("新上衣", category.getName());
        assertEquals(0, category.getSort());
        assertEquals(CommonStatus.ENABLED, category.getStatus());
        assertEquals(20L, category.getId());
        assertEquals(10L, category.getParentId());
    }

    @Test
    void updateBasicInfoKeepsFieldsWhenNull() {
        // Arrange
        Category category = existingCategory();

        // Act
        CategoryDomainService.updateBasicInfo(category, null, null, null);

        // Assert
        assertEquals("上衣", category.getName());
        assertEquals(3, category.getSort());
        assertEquals(CommonStatus.DISABLED, category.getStatus());
    }

    @Test
    void updateBasicInfoRejectsBlankName() {
        // Arrange
        Category category = existingCategory();

        // Act + Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class,
                        () -> CategoryDomainService.updateBasicInfo(category, "  ", 0, CommonStatus.ENABLED)).getCode());
    }

    @Test
    void updateBasicInfoRejectsMissingCategory() {
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(),
                assertThrows(BizException.class,
                        () -> CategoryDomainService.updateBasicInfo(null, "x", 0, null)).getCode());
    }

    @Test
    void noCycleAllowsMovingToAncestor() {
        assertDoesNotThrow(() -> CategoryDomainService.assertNoCycle(30L, 10L, nodes()));
    }

    @Test
    void noCycleRejectsMovingToDescendant() {
        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE.getCode(),
                assertThrows(BizException.class,
                        () -> CategoryDomainService.assertNoCycle(10L, 30L, nodes())).getCode());
    }

    @Test
    void noCycleAllowsMovingToRoot() {
        assertDoesNotThrow(() -> CategoryDomainService.assertNoCycle(20L, 0L, nodes()));
    }

    @Test
    void noCycleRejectsSelfAsParent() {
        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE.getCode(),
                assertThrows(BizException.class,
                        () -> CategoryDomainService.assertNoCycle(20L, 20L, nodes())).getCode());
    }

    @Test
    void noCycleRejectsMissingParent() {
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(),
                assertThrows(BizException.class,
                        () -> CategoryDomainService.assertNoCycle(20L, 999L, nodes())).getCode());
    }

    @Test
    void noCycleRejectsExistingLoopInParentChain() {
        // Arrange
        Map<Long, Category> loop = Map.of(
                10L, node(10L, 0L),
                20L, node(20L, 30L),
                30L, node(30L, 20L));

        // Act + Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE.getCode(),
                assertThrows(BizException.class,
                        () -> CategoryDomainService.assertNoCycle(10L, 20L, loop)).getCode());
    }

    private Category existingCategory() {
        Category category = new Category();
        category.setId(20L);
        category.setParentId(10L);
        category.setLevel(2);
        category.setName("上衣");
        category.setSort(3);
        category.setStatus(CommonStatus.DISABLED);
        return category;
    }
}
