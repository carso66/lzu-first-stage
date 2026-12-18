package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.domain.response.category.CategoryResponse;
import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * <p> @description 类目读操作门面单元测试：验证两遍扫描树组装及排序。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@ExtendWith(MockitoExtension.class)
class CategoryQueryFacadeImplTest {

    @Mock
    private CategoryDomainFacade categoryDomainFacade;

    private CategoryQueryFacadeImpl queryFacade;

    @BeforeEach
    void setUp() {
        queryFacade = new CategoryQueryFacadeImpl(categoryDomainFacade);
    }

    @Test
    void assemblesThreeLevelTreeEvenWhenChildAppearsBeforeParent() {
        // Arrange
        Category leaf = buildCategory(3L, 2L, "T恤", 3, 1);
        Category mid = buildCategory(2L, 1L, "上衣", 2, 1);
        Category root = buildCategory(1L, 0L, "服装", 1, 1);
        Category rootSecond = buildCategory(4L, 0L, "鞋靴", 1, 2);
        when(categoryDomainFacade.findAll()).thenReturn(List.of(leaf, mid, root, rootSecond));

        // Act
        List<CategoryResponse> tree = queryFacade.categoryTree();

        // Assert
        assertEquals(2, tree.size());
        assertEquals("服装", tree.get(0).getName());
        assertEquals("鞋靴", tree.get(1).getName());
        assertEquals(1, tree.get(0).getChildren().size());
        assertEquals("上衣", tree.get(0).getChildren().get(0).getName());
        assertEquals(1, tree.get(0).getChildren().get(0).getChildren().size());
        assertEquals("T恤", tree.get(0).getChildren().get(0).getChildren().get(0).getName());
    }

    @Test
    void returnsEmptyListWhenNoCategories() {
        // Arrange
        when(categoryDomainFacade.findAll()).thenReturn(List.of());

        // Act
        List<CategoryResponse> tree = queryFacade.categoryTree();

        // Assert
        assertTrue(tree.isEmpty());
    }

    private Category buildCategory(Long id, Long parentId, String name, int level, int sort) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setName(name);
        category.setLevel(level);
        category.setSort(sort);
        category.setStatus(CommonStatusEnum.ENABLED);
        return category;
    }
}
