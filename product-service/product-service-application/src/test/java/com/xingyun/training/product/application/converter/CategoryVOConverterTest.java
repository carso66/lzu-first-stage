package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.category.CategoryAttributeResponseVO;
import com.xingyun.training.product.application.domain.response.category.CategoryResponseVO;
import com.xingyun.training.product.client.response.CategoryAttributeResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 单元测试：CategoryVOConverter（Response -> ResponseVO，含树形递归）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryVOConverterTest {

    private final CategoryVOConverter converter = CategoryVOConverter.INSTANCE;

    private static CategoryResponse categoryResponse(long id, long parentId) {
        CategoryResponse response = new CategoryResponse();
        response.setId(id);
        response.setParentId(parentId);
        response.setName("类目" + id);
        response.setLevel(1);
        response.setSort(0);
        response.setStatus(1);
        return response;
    }

    @Test
    void toVOShouldMapTreeRecursively() {
        CategoryResponse root = categoryResponse(1L, 0L);
        root.setChildren(new ArrayList<>(List.of(categoryResponse(2L, 1L))));

        CategoryResponseVO vo = converter.toVO(root);

        assertEquals(1L, vo.getId());
        assertEquals("类目1", vo.getName());
        assertEquals(1, vo.getChildren().size());
        assertEquals(2L, vo.getChildren().get(0).getId());
    }

    @Test
    void toVOShouldMapAttributeResponse() {
        CategoryAttributeResponse response = new CategoryAttributeResponse();
        response.setAttributeId(7L);
        response.setAttributeName("颜色");
        response.setRequired(Boolean.TRUE);
        response.setSort(1);
        response.setOptions(List.of("白", "黑"));

        CategoryAttributeResponseVO vo = converter.toVO(response);

        assertEquals(7L, vo.getAttributeId());
        assertEquals("颜色", vo.getAttributeName());
        assertEquals(Boolean.TRUE, vo.getRequired());
        assertEquals(2, vo.getOptions().size());
    }
}
