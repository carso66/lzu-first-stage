package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.junit.jupiter.api.Test;

import java.util.AbstractList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AttributeTemplatePOConverterTest {

    private final AttributeTemplatePOConverter converter = AttributeTemplatePOConverter.INSTANCE;

    @Test
    void shouldWriteJsonAndSeparateFlags() throws Exception {
        // Arrange：两个标记故意取相反值。如果写反，下面的断言就会失败。
        AttributeTemplate template = new AttributeTemplate();
        template.setId(7L);
        template.setCategoryId(3L);
        template.setName("颜色");
        template.setOptions(List.of("红色", "蓝,白", "带\"引号\""));
        template.setSkuDimension(true);
        template.setRequired(false);
        template.setCreatedAt(1000L);
        template.setUpdatedAt(2000L);
        template.setVersion(2);

        // Act
        AttributeTemplatePO po = converter.toPO(template);

        // Assert：用 JSON 数组检查顺序和特殊字符，不按逗号拆字符串。
        assertEquals(7L, po.getId());
        assertEquals(3L, po.getCategoryId());
        assertEquals("颜色", po.getName());
        assertEquals(1, po.getSkuDimension());
        assertEquals(0, po.getRequiredFlag());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(2, po.getVersion());
        String[] options = new ObjectMapper().readValue(po.getOptions(), String[].class);
        assertArrayEquals(new String[]{"红色", "蓝,白", "带\"引号\""}, options);
        assertEquals(template, converter.toDomain(po));
    }

    @Test
    void shouldReadStoredJsonAndFlags() {
        AttributeTemplatePO po = new AttributeTemplatePO();
        po.setOptions("[\"棉\",\"麻\"]");
        po.setRequiredFlag(1);
        po.setSkuDimension(0);

        AttributeTemplate template = converter.toDomain(po);

        assertEquals(List.of("棉", "麻"), template.getOptions());
        assertEquals(Boolean.TRUE, template.getRequired());
        assertEquals(Boolean.FALSE, template.getSkuDimension());
    }

    @Test
    void shouldDistinguishEmptyListFromNull() {
        AttributeTemplate template = new AttributeTemplate();
        template.setOptions(List.of());

        AttributeTemplatePO po = converter.toPO(template);

        assertEquals("[]", po.getOptions());
        assertEquals(List.of(), converter.toDomain(po).getOptions());
    }

    @Test
    void shouldPreserveNullFields() {
        AttributeTemplatePO po = converter.toPO(new AttributeTemplate());
        AttributeTemplate template = converter.toDomain(new AttributeTemplatePO());

        assertNull(po.getOptions());
        assertNull(po.getRequiredFlag());
        assertNull(po.getSkuDimension());
        assertNull(template.getOptions());
        assertNull(template.getRequired());
        assertNull(template.getSkuDimension());
    }

    @Test
    void shouldRejectMalformedJson() {
        AttributeTemplatePO po = new AttributeTemplatePO();
        po.setOptions("[broken");

        BizException error = assertThrows(BizException.class, () -> converter.toDomain(po));

        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
        assertNotNull(error.getCause());
    }

    @Test
    void shouldRejectTrailingJsonArray() {
        AttributeTemplatePO po = new AttributeTemplatePO();
        po.setOptions("[] []");

        BizException error = assertThrows(BizException.class, () -> converter.toDomain(po));

        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
        assertInstanceOf(JsonProcessingException.class, error.getCause());
    }

    @Test
    void shouldKeepCauseWhenOptionsCannotBeWritten() {
        // 模拟序列化时无法读取列表元素的情况。
        AttributeTemplate template = new AttributeTemplate();
        template.setOptions(new AbstractList<>() {
            @Override
            public String get(int index) {
                throw new IllegalStateException("无法读取选项");
            }

            @Override
            public int size() {
                return 1;
            }
        });

        BizException error = assertThrows(BizException.class, () -> converter.toPO(template));

        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
        assertInstanceOf(JsonProcessingException.class, error.getCause());
    }

    @Test
    void shouldRejectUnknownFlag() {
        AttributeTemplatePO po = new AttributeTemplatePO();
        po.setRequiredFlag(2);

        BizException error = assertThrows(BizException.class, () -> converter.toDomain(po));

        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }

    @Test
    void shouldReturnNullForNullObjects() {
        assertNull(converter.toPO(null));
        assertNull(converter.toDomain(null));
    }
}
