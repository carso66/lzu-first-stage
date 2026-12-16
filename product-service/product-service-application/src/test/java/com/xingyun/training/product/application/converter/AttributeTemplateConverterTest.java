package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：AttributeTemplateConverter。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class AttributeTemplateConverterTest {

    private final AttributeTemplateConverter converter = AttributeTemplateConverter.INSTANCE;

    @Test
    void toDomainShouldMapCreateRequest() {
        AttributeTemplateCreateRequest request = new AttributeTemplateCreateRequest();
        request.setName("颜色");
        request.setOptions(List.of("白", "黑"));
        request.setSkuDimension(Boolean.TRUE);

        AttributeTemplate template = converter.toDomain(request);

        assertEquals("颜色", template.getName());
        assertEquals(2, template.getOptions().size());
        assertEquals(Boolean.TRUE, template.getSkuDimension());
        assertNull(template.getId());
    }

    @Test
    void toResponseShouldMapFields() {
        AttributeTemplate template = new AttributeTemplate();
        template.setId(7L);
        template.setName("颜色");
        template.setOptions(List.of("白"));
        template.setSkuDimension(Boolean.FALSE);

        AttributeTemplateResponse response = converter.toResponse(template);

        assertEquals(7L, response.getId());
        assertEquals("颜色", response.getName());
        assertEquals(1, response.getOptions().size());
        assertEquals(Boolean.FALSE, response.getSkuDimension());
    }
}
