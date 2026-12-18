package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.domain.model.category.Category;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class CategoryQueryFacadeImplTest {
    @Test
    void buildsTreeFromOneReadEvenWhenAChildArrivesBeforeItsParent() {
        CategoryDomainFacade categories = mock(CategoryDomainFacade.class);
        when(categories.findAll()).thenReturn(List.of(category(3, 1), category(2, 1), category(1, 0)));
        var facade = new CategoryQueryFacadeImpl(categories);

        List<CategoryResponse> tree = facade.tree();

        verify(categories).findAll();
        verifyNoMoreInteractions(categories);
        assertThat(tree).extracting(CategoryResponse::getId).containsExactly(1L);
        assertThat(tree.getFirst().getChildren()).extracting(CategoryResponse::getId).containsExactly(3L, 2L);
    }

    private Category category(long id, long parentId) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        return category;
    }
}
