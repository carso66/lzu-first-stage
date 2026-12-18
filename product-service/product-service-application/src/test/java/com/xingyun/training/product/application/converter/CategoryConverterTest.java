package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.enums.category.CommonStatus;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：CategoryConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
class CategoryConverterTest {

    @Test
    void shouldReturnNullWhenInputIsNull() {
        CategoryResponse response = CategoryConverter.INSTANCE.toResponse(null);
        assertNull(response);
    }

    @Test
    void shouldConvertToResponseWithAllFields() {
        Category category = buildCategory();

        CategoryResponse response = CategoryConverter.INSTANCE.toResponse(category);

        assertEquals(1L, response.getId());
        assertEquals(0L, response.getParentId());
        assertEquals("手机", response.getName());
        assertEquals(1, response.getLevel());
        assertEquals(10, response.getSort());
        assertEquals(CommonStatus.ENABLED.getCode(), response.getStatus());
        assertNull(response.getChildren());
    }

    @Test
    void shouldConvertToResponseWithNullStatus() {
        Category category = buildCategory();
        category.setStatus(null);

        CategoryResponse response = CategoryConverter.INSTANCE.toResponse(category);

        assertNotNull(response);
        assertNull(response.getStatus());
    }

    private Category buildCategory() {
        Category category = new Category();
        category.setId(1L);
        category.setParentId(0L);
        category.setName("手机");
        category.setLevel(1);
        category.setSort(10);
        category.setStatus(CommonStatus.ENABLED);
        return category;
    }
}