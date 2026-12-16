package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.request.CategoryAttributeBindRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 单元测试：CategoryConverter（Domain <-> client 契约）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryConverterTest {

    private final CategoryConverter converter = CategoryConverter.INSTANCE;

    @Test
    void toDomainShouldMapCreateRequest() {
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setParentId(2L);
        request.setName("女装");
        request.setSort(5);
        request.setStatus(1);

        Category category = converter.toDomain(request);

        assertEquals(2L, category.getParentId());
        assertEquals("女装", category.getName());
        assertEquals(5, category.getSort());
        assertEquals(1, category.getStatus());
        assertNull(category.getLevel());
    }

    @Test
    void toDomainShouldMapUpdateRequest() {
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setId(3L);
        request.setParentId(0L);

        Category category = converter.toDomain(request);

        assertEquals(3L, category.getId());
        assertEquals(0L, category.getParentId());
        assertNull(category.getName());
    }

    @Test
    void toDomainShouldMapBindRequestWithoutCategoryId() {
        CategoryAttributeBindRequest request = new CategoryAttributeBindRequest();
        request.setAttributeId(7L);
        request.setRequired(Boolean.TRUE);
        request.setSort(2);

        CategoryAttribute relation = converter.toDomain(request);

        assertEquals(7L, relation.getAttributeId());
        assertEquals(Boolean.TRUE, relation.getRequired());
        assertEquals(2, relation.getSort());
        assertNull(relation.getCategoryId());
    }

    @Test
    void toAttributeListShouldMapAllItems() {
        CategoryAttributeBindRequest first = new CategoryAttributeBindRequest();
        first.setAttributeId(7L);
        CategoryAttributeBindRequest second = new CategoryAttributeBindRequest();
        second.setAttributeId(8L);

        List<CategoryAttribute> relations = converter.toAttributeList(List.of(first, second));

        assertEquals(2, relations.size());
        assertEquals(8L, relations.get(1).getAttributeId());
    }

    @Test
    void toResponseShouldMapFieldsAndLeaveChildrenEmpty() {
        Category category = new Category();
        category.setId(3L);
        category.setParentId(2L);
        category.setName("女装");
        category.setLevel(2);
        category.setSort(1);
        category.setStatus(1);

        CategoryResponse response = converter.toResponse(category);

        assertEquals(3L, response.getId());
        assertEquals(2L, response.getParentId());
        assertEquals("女装", response.getName());
        assertEquals(2, response.getLevel());
        assertEquals(1, response.getStatus());
        assertTrue(response.getChildren().isEmpty());
    }
}
