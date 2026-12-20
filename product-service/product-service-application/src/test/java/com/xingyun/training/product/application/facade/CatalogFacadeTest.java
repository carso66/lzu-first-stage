package com.xingyun.training.product.application.facade;

import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.application.facade.cmd.impl.AttributeTemplateCmdFacadeImpl;
import com.xingyun.training.product.application.facade.cmd.impl.CategoryCmdFacadeImpl;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.query.impl.AttributeTemplateQueryFacadeImpl;
import com.xingyun.training.product.application.facade.query.impl.CategoryQueryFacadeImpl;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CatalogFacadeTest {
    private final UserAbilityProvider users = mock(UserAbilityProvider.class);
    private final CategoryDomainFacade categories = mock(CategoryDomainFacade.class);
    private final AttributeTemplateDomainFacade templates = mock(AttributeTemplateDomainFacade.class);
    private final CategoryCmdFacadeImpl cmd = new CategoryCmdFacadeImpl(categories, users);

    private Category node(long id, long parentId) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setLevel(parentId == 0 ? 1 : 2);
        category.setName("类目" + id);
        category.setStatus(CommonStatus.ENABLED);
        return category;
    }

    @Test
    void shouldBuildTreeInOneQueryEvenWhenChildrenComeFirst() {
        // Arrange
        when(categories.findAll()).thenReturn(List.of(node(3, 2), node(4, 1), node(2, 1), node(1, 0)));
        // Act
        var tree = new CategoryQueryFacadeImpl(categories).categoryTree();
        // Assert
        assertEquals(1, tree.size());
        var children = tree.getFirst().getChildren();
        assertEquals(4L, children.getFirst().getId());
        assertEquals(3L, children.getLast().getChildren().getFirst().getId());
        verify(categories).findAll();
        verifyNoMoreInteractions(categories);
    }

    @Test
    void shouldRefuseDisabledParentBeforeSave() {
        // Arrange
        Category parent = node(1, 0);
        parent.setStatus(CommonStatus.DISABLED);
        when(categories.getById(1L)).thenReturn(parent);
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setParentId(1L);
        request.setName("上衣");
        // Act
        var error = assertThrows(BizException.class, () -> cmd.createCategory(request));
        // Assert
        assertEquals(400, error.getCode());
        verify(categories, never()).create(any());
    }

    @Test
    void shouldRejectMoveUnderChildBeforeAnyWrite() {
        // Arrange
        Category root = node(1, 0);
        when(categories.getById(1L)).thenReturn(root);
        when(categories.findAll()).thenReturn(List.of(root, node(2, 1)));
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setParentId(2L);
        // Act
        var error = assertThrows(BizException.class, () -> cmd.updateCategory(1L, request));
        // Assert
        assertEquals(4003, error.getCode());
        verify(categories, never()).update(anyLong(), any());
    }

    @Test
    void shouldExcludeSelfAndRejectAnotherSiblingWithSameName() {
        // Arrange
        when(categories.getById(2L)).thenReturn(node(2, 1));
        when(categories.existsSiblingName(1L, "上衣", 2L)).thenReturn(true);
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setName(" 上衣 ");
        // Act
        var error = assertThrows(BizException.class, () -> cmd.updateCategory(2L, request));
        // Assert
        assertEquals(4002, error.getCode());
        verify(categories, never()).update(anyLong(), any());
    }

    @Test
    void shouldRejectDuplicateTemplateBeforeSave() {
        // Arrange
        AttributeTemplateCreateRequest request = new AttributeTemplateCreateRequest();
        request.setCategoryId(3L);
        request.setName("颜色");
        when(templates.existsByCategoryIdAndName(3L, "颜色")).thenReturn(true);
        var attributeCmd = new AttributeTemplateCmdFacadeImpl(categories, templates, users);
        // Act
        var error = assertThrows(BizException.class, () -> attributeCmd.createAttributeTemplate(request));
        // Assert
        assertEquals(409, error.getCode());
        verify(categories).getById(3L);
        verify(templates, never()).create(any());
    }

    @Test
    void shouldAllowListingAllTemplatesAndEmptyCatalog() {
        // Arrange
        var attributeQuery = new AttributeTemplateQueryFacadeImpl(templates);
        var categoryQuery = new CategoryQueryFacadeImpl(categories);
        // Act
        var all = attributeQuery.listAttributeTemplates(null);
        var tree = categoryQuery.categoryTree();
        // Assert
        assertTrue(all.isEmpty());
        assertTrue(tree.isEmpty());
        verify(templates).listByCategoryId(null);
    }
}
