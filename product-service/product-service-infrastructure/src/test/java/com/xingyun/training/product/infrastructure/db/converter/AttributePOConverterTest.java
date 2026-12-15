package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributePO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：AttributePOConverter 的 options JSON 序列化与规格维度标记。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class AttributePOConverterTest {

    @Test
    void optionsListIsSerializedToJson() {
        // Arrange
        AttributeTemplate template = new AttributeTemplate();
        template.setName("颜色");
        template.setOptions(List.of("白", "黑"));
        template.setSkuDimension(Boolean.TRUE);

        // Act
        AttributePO po = AttributePOConverter.INSTANCE.toPO(template);

        // Assert
        assertEquals("[\"白\",\"黑\"]", po.getOptions());
        assertEquals(1, po.getSkuDimension());
    }

    @Test
    void jsonIsDeserializedBackToList() {
        // Arrange
        AttributePO po = new AttributePO();
        po.setName("尺码");
        po.setOptions("[\"M\",\"L\"]");
        po.setSkuDimension(0);

        // Act
        AttributeTemplate template = AttributePOConverter.INSTANCE.toDomain(po);

        // Assert
        assertEquals(List.of("M", "L"), template.getOptions());
        assertEquals(Boolean.FALSE, template.getSkuDimension());
    }

    @Test
    void nullAndBlankOptionsStayNull() {
        // Act & Assert
        assertNull(AttributePOConverter.INSTANCE.fromOptions(null));
        assertEquals("[]", AttributePOConverter.INSTANCE.fromOptions(List.of()));
        assertNull(AttributePOConverter.INSTANCE.toOptions(null));
        assertNull(AttributePOConverter.INSTANCE.toOptions("  "));
    }

    @Test
    void dimensionFlagTreatsNullAsFalse() {
        // Act & Assert
        assertEquals(0, AttributePOConverter.INSTANCE.toDimensionFlag(null));
        assertEquals(Boolean.FALSE, AttributePOConverter.INSTANCE.toSkuDimension(null));
        assertEquals(Boolean.TRUE, AttributePOConverter.INSTANCE.toSkuDimension(1));
    }
}
