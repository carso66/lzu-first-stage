package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.category.CategoryAttributeBindVO;
import com.xingyun.training.product.application.domain.request.category.CategoryAttributesListRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryAttributesSaveRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryUpdateRequestVO;
import com.xingyun.training.product.client.request.CategoryAttributeBindRequest;
import com.xingyun.training.product.client.request.CategoryAttributesListRequest;
import com.xingyun.training.product.client.request.CategoryAttributesSaveRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 单元测试：CategoryRequestConverter（RequestVO -> client Request）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryRequestConverterTest {

    private final CategoryRequestConverter converter = CategoryRequestConverter.INSTANCE;

    @Test
    void toRequestShouldMapCreateVO() {
        CategoryCreateRequestVO vo = new CategoryCreateRequestVO();
        vo.setParentId(2L);
        vo.setName("女装");
        vo.setSort(3);
        vo.setStatus(1);

        CategoryCreateRequest request = converter.toRequest(vo);

        assertEquals(2L, request.getParentId());
        assertEquals("女装", request.getName());
        assertEquals(3, request.getSort());
        assertEquals(1, request.getStatus());
    }

    @Test
    void toRequestShouldMapUpdateVO() {
        CategoryUpdateRequestVO vo = new CategoryUpdateRequestVO();
        vo.setId(3L);
        vo.setParentId(0L);

        CategoryUpdateRequest request = converter.toRequest(vo);

        assertEquals(3L, request.getId());
        assertEquals(0L, request.getParentId());
    }

    @Test
    void toRequestShouldMapBindVO() {
        CategoryAttributeBindVO vo = new CategoryAttributeBindVO();
        vo.setAttributeId(7L);
        vo.setRequired(Boolean.TRUE);
        vo.setSort(1);

        CategoryAttributeBindRequest request = converter.toRequest(vo);

        assertEquals(7L, request.getAttributeId());
        assertEquals(Boolean.TRUE, request.getRequired());
        assertEquals(1, request.getSort());
    }

    @Test
    void toRequestShouldMapSaveVOWithBindings() {
        CategoryAttributeBindVO first = new CategoryAttributeBindVO();
        first.setAttributeId(7L);
        CategoryAttributeBindVO second = new CategoryAttributeBindVO();
        second.setAttributeId(8L);
        CategoryAttributesSaveRequestVO vo = new CategoryAttributesSaveRequestVO();
        vo.setCategoryId(3L);
        vo.setAttributes(List.of(first, second));

        CategoryAttributesSaveRequest request = converter.toRequest(vo);

        assertEquals(3L, request.getCategoryId());
        assertEquals(2, request.getAttributes().size());
        assertEquals(8L, request.getAttributes().get(1).getAttributeId());
    }

    @Test
    void toRequestShouldMapAttributesListVO() {
        CategoryAttributesListRequestVO vo = new CategoryAttributesListRequestVO();
        vo.setCategoryId(3L);

        CategoryAttributesListRequest request = converter.toRequest(vo);

        assertEquals(3L, request.getCategoryId());
    }
}
