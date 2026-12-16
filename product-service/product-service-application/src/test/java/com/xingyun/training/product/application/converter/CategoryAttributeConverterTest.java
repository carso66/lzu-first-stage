package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.CategoryAttributeResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 单元测试：CategoryAttributeConverter（关系 + 属性定义双来源合成）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryAttributeConverterTest {

    private final CategoryAttributeConverter converter = CategoryAttributeConverter.INSTANCE;

    private static CategoryAttribute relation(long attributeId, boolean required) {
        CategoryAttribute relation = new CategoryAttribute();
        relation.setCategoryId(3L);
        relation.setAttributeId(attributeId);
        relation.setRequired(required);
        relation.setSort(1);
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
    void toResponseShouldMergeRelationAndTemplate() {
        CategoryAttributeResponse response = converter.toResponse(relation(7L, true), template(7L, "颜色"));

        assertEquals(7L, response.getAttributeId());
        assertEquals("颜色", response.getAttributeName());
        assertEquals(Boolean.TRUE, response.getRequired());
        assertEquals(1, response.getSort());
        assertEquals(Boolean.TRUE, response.getSkuDimension());
        assertEquals(2, response.getOptions().size());
    }

    @Test
    void toResponseShouldTolerateMissingTemplate() {
        CategoryAttributeResponse response = converter.toResponse(relation(7L, false), null);

        assertEquals(7L, response.getAttributeId());
        assertNull(response.getAttributeName());
        assertEquals(Boolean.FALSE, response.getRequired());
    }

    @Test
    void toResponseListShouldJoinByAttributeId() {
        List<CategoryAttributeResponse> list = converter.toResponseList(
                List.of(relation(7L, true), relation(8L, false)),
                List.of(template(7L, "颜色")));

        assertEquals(2, list.size());
        assertEquals("颜色", list.get(0).getAttributeName());
        assertNull(list.get(1).getAttributeName());
    }

    @Test
    void toResponseListShouldReturnEmptyForEmptyRelations() {
        assertTrue(converter.toResponseList(List.of(), List.of(template(7L, "颜色"))).isEmpty());
        assertTrue(converter.toResponseList(null, null).isEmpty());
    }
}
