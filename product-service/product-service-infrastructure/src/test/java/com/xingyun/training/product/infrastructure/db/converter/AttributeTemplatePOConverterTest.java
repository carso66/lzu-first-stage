package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 检查属性模板选项和布尔标记的真实转换结果。 */
class AttributeTemplatePOConverterTest {

    private final AttributeTemplatePOConverter converter = AttributeTemplatePOConverter.INSTANCE;

    @Test
    void toPOWritesOptionsAsJsonAndFlagsAsNumbers() {
        // Arrange
        AttributeTemplate template = new AttributeTemplate();
        template.setId(8L);
        template.setCategoryId(5L);
        template.setName("颜色");
        template.setOptions(List.of("红色,亮面", "带\"引号\""));
        template.setSkuDimension(true);
        template.setRequired(false);
        template.setCreatedAt(1000L);
        template.setUpdatedAt(2000L);
        template.setVersion(3);

        // Act
        AttributeTemplatePO po = converter.toPO(template);

        // Assert
        assertEquals(8L, po.getId());
        assertEquals(5L, po.getCategoryId());
        assertEquals("颜色", po.getName());
        assertEquals("[\"红色,亮面\",\"带\\\"引号\\\"\"]", po.getOptions());
        assertEquals(1, po.getSkuDimension());
        assertEquals(0, po.getRequired());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(3, po.getVersion());
    }

    @Test
    void toDomainReadsOptionsInOrderAndRestoresFlags() {
        // Arrange
        AttributeTemplatePO po = new AttributeTemplatePO();
        po.setId(8L);
        po.setCategoryId(5L);
        po.setName("尺寸");
        po.setOptions("[\"S\",\"M\",\"L\"]");
        po.setSkuDimension(0);
        po.setRequired(1);
        po.setCreatedAt(1000L);
        po.setUpdatedAt(2000L);
        po.setVersion(3);

        // Act
        AttributeTemplate template = converter.toDomain(po);

        // Assert
        assertEquals(8L, template.getId());
        assertEquals(5L, template.getCategoryId());
        assertEquals("尺寸", template.getName());
        assertEquals(List.of("S", "M", "L"), template.getOptions());
        assertEquals(false, template.getSkuDimension());
        assertEquals(true, template.getRequired());
        assertEquals(1000L, template.getCreatedAt());
        assertEquals(2000L, template.getUpdatedAt());
        assertEquals(3, template.getVersion());
    }

    @Test
    void roundTripKeepsCommasAndQuotesInsideOneOption() {
        // Arrange
        AttributeTemplate template = new AttributeTemplate();
        template.setOptions(List.of("红色,亮面", "带\"引号\""));

        // Act
        AttributeTemplate restored = converter.toDomain(converter.toPO(template));

        // Assert
        assertEquals(template.getOptions(), restored.getOptions());
    }

    @Test
    void preservesNullObjects() {
        // Arrange
        AttributeTemplate template = null;
        AttributeTemplatePO po = null;

        // Act
        AttributeTemplatePO convertedPO = converter.toPO(template);
        AttributeTemplate convertedTemplate = converter.toDomain(po);

        // Assert
        assertNull(convertedPO);
        assertNull(convertedTemplate);
    }

    @Test
    void preservesNullOptionsAndFlags() {
        // Arrange
        AttributeTemplate template = new AttributeTemplate();
        AttributeTemplatePO po = new AttributeTemplatePO();

        // Act
        AttributeTemplatePO convertedPO = converter.toPO(template);
        AttributeTemplate convertedTemplate = converter.toDomain(po);

        // Assert
        assertNull(convertedPO.getOptions());
        assertNull(convertedPO.getSkuDimension());
        assertNull(convertedPO.getRequired());
        assertNull(convertedTemplate.getOptions());
        assertNull(convertedTemplate.getSkuDimension());
        assertNull(convertedTemplate.getRequired());
    }

    @Test
    void emptyListRoundTripUsesEmptyJsonArray() {
        // Arrange
        AttributeTemplate template = new AttributeTemplate();
        template.setOptions(List.of());

        // Act
        AttributeTemplatePO po = converter.toPO(template);
        AttributeTemplate restored = converter.toDomain(po);

        // Assert
        assertEquals("[]", po.getOptions());
        assertEquals(List.of(), restored.getOptions());
    }

    @Test
    void rejectsMalformedOptionsText() {
        // Arrange
        AttributeTemplatePO po = new AttributeTemplatePO();
        po.setOptions("[\"红色\"] []");

        // Act
        BizException error = assertThrows(BizException.class, () -> converter.toDomain(po));

        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }

    @Test
    void rejectsUnknownFlagValue() {
        // Arrange
        AttributeTemplatePO po = new AttributeTemplatePO();
        po.setSkuDimension(2);

        // Act
        BizException error = assertThrows(BizException.class, () -> converter.toDomain(po));

        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
    }
}
