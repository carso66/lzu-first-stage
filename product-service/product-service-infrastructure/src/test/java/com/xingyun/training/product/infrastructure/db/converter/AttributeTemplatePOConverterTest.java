package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * <p> @description 属性模板 PO 转换测试：options JSON 与布尔位互转。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class AttributeTemplatePOConverterTest {

    @Test
    void roundTripsOptionsAndBooleanFlags() {
        // Arrange
        AttributeTemplate template = new AttributeTemplate();
        template.setId(1L);
        template.setCategoryId(2L);
        template.setName("颜色");
        template.setOptions(List.of("白色", "黑色"));
        template.setSkuDimension(true);
        template.setRequired(true);

        // Act
        AttributeTemplatePO po = AttributeTemplatePOConverter.INSTANCE.toPO(template);

        // Assert
        assertEquals(1, po.getSkuDimension());
        assertEquals(1, po.getRequiredFlag());
        assertNotNull(po.getOptions());

        // Act round-trip
        AttributeTemplate back = AttributeTemplatePOConverter.INSTANCE.toDomain(po);

        // Assert
        assertEquals(List.of("白色", "黑色"), back.getOptions());
        assertEquals(Boolean.TRUE, back.getSkuDimension());
        assertEquals(Boolean.TRUE, back.getRequired());
    }

    @Test
    void mapsNullOptionsToNull() {
        // Arrange
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(2L);
        template.setName("面料");

        // Act
        AttributeTemplatePO po = AttributeTemplatePOConverter.INSTANCE.toPO(template);

        // Assert
        assertEquals(null, po.getOptions());
        assertEquals(0, po.getSkuDimension());
    }
}
