package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.request.CategoryAttributesListRequest;
import com.xingyun.training.product.client.response.CategoryAttributeResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：CategoryQueryFacadeImplTest，覆盖 O(N) 树组装与属性定义批量 enrich。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryQueryFacadeImplTest {

    private static final long ROOT_ID = 1L;
    private static final long CHILD_ID = 2L;
    private static final long OTHER_ROOT_ID = 3L;
    private static final long COLOR_ID = 7L;
    private static final long SIZE_ID = 8L;
    private static final long MISSING_ID = 99L;
    private static final long ORPHAN_PARENT_ID = 88L;

    private final CategoryDomainFacade categoryDomainFacade = mock(CategoryDomainFacade.class);
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade =
            mock(AttributeTemplateDomainFacade.class);
    private final CategoryQueryFacadeImpl facade =
            new CategoryQueryFacadeImpl(categoryDomainFacade, attributeTemplateDomainFacade);

    private static Category category(long id, long parentId, int level) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setLevel(level);
        category.setName("类目" + id);
        category.setStatus(1);
        return category;
    }

    private static CategoryAttribute relation(long attributeId, boolean required) {
        CategoryAttribute relation = new CategoryAttribute();
        relation.setAttributeId(attributeId);
        relation.setRequired(required);
        relation.setSort(0);
        return relation;
    }

    private static AttributeTemplate template(long id, String name) {
        AttributeTemplate template = new AttributeTemplate();
        template.setId(id);
        template.setName(name);
        template.setOptions(List.of("白", "黑"));
        template.setSkuDimension(Boolean.TRUE);
        return template;
    }

    @Test
    void treeShouldBuildHierarchyInOnePass() {
        // Arrange：root -> child，另有一个独立 root
        when(categoryDomainFacade.listAll()).thenReturn(List.of(
                category(ROOT_ID, 0L, 1),
                category(CHILD_ID, ROOT_ID, 2),
                category(OTHER_ROOT_ID, 0L, 1)));

        // Act
        List<CategoryResponse> roots = facade.tree();

        // Assert
        assertEquals(2, roots.size());
        assertEquals(ROOT_ID, roots.get(0).getId());
        assertEquals(1, roots.get(0).getChildren().size());
        assertEquals(CHILD_ID, roots.get(0).getChildren().get(0).getId());
        assertEquals(0, roots.get(1).getChildren().size());
    }

    @Test
    void treeShouldReturnEmptyWhenNoCategory() {
        // Arrange
        when(categoryDomainFacade.listAll()).thenReturn(List.of());

        // Act / Assert
        assertTrue(facade.tree().isEmpty());
    }

    @Test
    void treeShouldTreatMissingParentAsRoot() {
        // Arrange：父节点不在结果集（可能被禁用），不能丢节点
        when(categoryDomainFacade.listAll()).thenReturn(List.of(category(CHILD_ID, ORPHAN_PARENT_ID, 2)));

        // Act
        List<CategoryResponse> roots = facade.tree();

        // Assert
        assertEquals(1, roots.size());
        assertEquals(CHILD_ID, roots.get(0).getId());
    }

    @Test
    void listAttributesShouldEnrichDefinitionsInSingleBatch() {
        // Arrange：两条关系，只有一条能查到属性定义
        Category category = category(ROOT_ID, 0L, 1);
        category.getAttributes().add(relation(COLOR_ID, true));
        category.getAttributes().add(relation(MISSING_ID, false));
        when(categoryDomainFacade.getById(ROOT_ID, true)).thenReturn(category);
        when(attributeTemplateDomainFacade.findByIds(List.of(COLOR_ID, MISSING_ID)))
                .thenReturn(List.of(template(COLOR_ID, "颜色")));
        CategoryAttributesListRequest request = new CategoryAttributesListRequest();
        request.setCategoryId(ROOT_ID);

        // Act
        List<CategoryAttributeResponse> response = facade.listAttributes(request);

        // Assert
        assertEquals(2, response.size());
        assertEquals("颜色", response.get(0).getAttributeName());
        assertEquals(Boolean.TRUE, response.get(0).getRequired());
        assertEquals(Boolean.TRUE, response.get(0).getSkuDimension());
        assertEquals(2, response.get(0).getOptions().size());
        assertNull(response.get(1).getAttributeName());
        verify(attributeTemplateDomainFacade).findByIds(List.of(COLOR_ID, MISSING_ID));
    }
}
