package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 真实运行生成的 MapStruct 实现，验证响应字段和可变列表隔离。 */
class AttributeTemplateConverterTest {
    private final AttributeTemplateConverter converter = AttributeTemplateConverter.INSTANCE;

    /** 六个契约字段完整映射，可选值不转成数据库 JSON，也不共享原集合。 */
    @Test
    void copiesAllResponseFieldsAndOptions() {
        AttributeTemplate template = node(20L);
        template.setOptions(new ArrayList<>(Arrays.asList("中文", "a\"b", "", "  ", null, "中文")));
        AttributeTemplateResponse response = converter.toResponse(template);

        assertEquals(20L, response.getId());
        assertEquals(10L, response.getCategoryId());
        assertEquals("颜色", response.getName());
        assertEquals(template.getOptions(), response.getOptions());
        assertTrue(response.getSkuDimension());
        assertFalse(response.getRequired());
        assertNotSame(template.getOptions(), response.getOptions());
        response.getOptions().add("仅响应修改");
        assertEquals(6, template.getOptions().size());
    }

    /** 转换器不构造虚假的空对象，null 输入仍为 null，空列表则保持非 null 空列表。 */
    @Test
    void handlesNullAndEmptyInputs() {
        assertNull(converter.toResponse(null));
        assertNull(converter.toResponses(null));
        assertNotNull(converter.toResponses(List.of()));
        assertTrue(converter.toResponses(List.of()).isEmpty());
    }

    /** 列表转换保留原顺序，不能靠转换器偷偷排序而掩盖上游顺序问题。 */
    @Test
    void preservesListOrderWithoutSharingElements() {
        AttributeTemplate first = node(30L);
        AttributeTemplate second = node(20L);
        List<AttributeTemplateResponse> responses = converter.toResponses(List.of(first, second));
        assertEquals(List.of(30L, 20L), responses.stream().map(AttributeTemplateResponse::getId).toList());
        responses.getFirst().setName("响应副本");
        assertEquals("颜色", first.getName());
    }

    /** 构造带独立列表的领域对象；元数据不属于当前响应契约。 */
    private AttributeTemplate node(Long id) {
        AttributeTemplate template = new AttributeTemplate();
        template.setId(id);
        template.setCategoryId(10L);
        template.setName("颜色");
        template.setOptions(new ArrayList<>());
        template.setSkuDimension(true);
        template.setRequired(false);
        template.setCreatedAt(1000L);
        template.setUpdatedAt(2000L);
        template.setVersion(3);
        return template;
    }
}
