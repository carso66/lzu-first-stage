package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 类目树 O(N) 组装测试：一次查询、正确挂接父子层级。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryQueryFacadeImplTest {

    private Category category(Long id, Long parentId, String name) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setName(name);
        category.setLevel(parentId == 0L ? 1 : 2);
        category.setSort(0);
        category.setStatus(CommonStatus.ENABLED);
        return category;
    }

    @Test
    void buildsTreeWithSingleFindAll() {
        // Arrange
        CategoryDomainFacade facade = mock(CategoryDomainFacade.class);
        when(facade.findAll()).thenReturn(List.of(
                category(1L, 0L, "服装"),
                category(2L, 1L, "上衣"),
                category(3L, 2L, "T恤"),
                category(4L, 0L, "数码")));
        CategoryQueryFacadeImpl queryFacade = new CategoryQueryFacadeImpl(facade);

        // Act
        List<CategoryResponse> roots = queryFacade.tree();

        // Assert
        assertEquals(2, roots.size());
        CategoryResponse clothing = roots.get(0);
        assertEquals("服装", clothing.getName());
        assertEquals(1, clothing.getChildren().size());
        assertEquals("上衣", clothing.getChildren().get(0).getName());
        assertEquals("T恤", clothing.getChildren().get(0).getChildren().get(0).getName());
        verify(facade, times(1)).findAll();
    }
}
