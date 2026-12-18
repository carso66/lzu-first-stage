package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.enums.category.CommonStatus;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 单元测试：CategoryQueryFacadeImpl（类目树 O(N) 组装），按 AAA 组织。
 */
class CategoryQueryFacadeImplTest {

    private final CategoryDomainFacade categoryDomainFacade = mock(CategoryDomainFacade.class);
    private final CategoryQueryFacadeImpl facade = new CategoryQueryFacadeImpl(categoryDomainFacade);

    @Test
    void treeShouldBuildHierarchy() {
        // Arrange
        Category root = new Category();
        root.setId(1L);
        root.setParentId(0L);
        root.setName("手机");
        root.setLevel(1);
        root.setSort(0);
        root.setStatus(CommonStatus.ENABLED);
        Category child = new Category();
        child.setId(2L);
        child.setParentId(1L);
        child.setName("苹果");
        child.setLevel(2);
        child.setSort(0);
        child.setStatus(CommonStatus.ENABLED);
        when(categoryDomainFacade.findAll()).thenReturn(List.of(root, child));

        // Act
        List<CategoryResponse> tree = facade.tree();

        // Assert
        assertEquals(1, tree.size());
        assertEquals("手机", tree.get(0).getName());
        assertEquals(1, tree.get(0).getChildren().size());
        assertEquals("苹果", tree.get(0).getChildren().get(0).getName());
    }
}
