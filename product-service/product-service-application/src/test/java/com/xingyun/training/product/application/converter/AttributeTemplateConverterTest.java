package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 单元测试：AttributeTemplateConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
class AttributeTemplateConverterTest {

    @Test
    void shouldReturnNullWhenInputIsNull() {
        AttributeTemplateResponse response = AttributeTemplateConverter.INSTANCE.toResponse(null);
        assertNull(response);
    }

    @Test
    void shouldConvertToResponseWithAllFields() {
        AttributeTemplate template = buildTemplate();

        AttributeTemplateResponse response = AttributeTemplateConverter.INSTANCE.toResponse(template);

        assertEquals(1L, response.getId());
        assertEquals(10L, response.getCategoryId());
        assertEquals("颜色", response.getName());
        assertEquals(List.of("红色", "蓝色"), response.getOptions());
        assertTrue(response.getSkuDimension());
        assertTrue(response.getRequired());
    }

    @Test
    void shouldConvertToResponseWithNullOptionalFields() {
        AttributeTemplate template = new AttributeTemplate();
        template.setId(1L);
        template.setCategoryId(10L);
        template.setName("颜色");
        template.setOptions(null);
        template.setSkuDimension(null);
        template.setRequired(null);

        AttributeTemplateResponse response = AttributeTemplateConverter.INSTANCE.toResponse(template);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("颜色", response.getName());
        assertNull(response.getOptions());
        assertNull(response.getSkuDimension());
        assertNull(response.getRequired());
    }

    private AttributeTemplate buildTemplate() {
        AttributeTemplate template = new AttributeTemplate();
        template.setId(1L);
        template.setCategoryId(10L);
        template.setName("颜色");
        template.setOptions(List.of("红色", "蓝色"));
        template.setSkuDimension(true);
        template.setRequired(true);
        return template;
    }
}