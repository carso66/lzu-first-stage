package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 单元测试：AttributeTemplatePOConverterTest，验证布尔标记与 options JSON 往返转换。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
class AttributeTemplatePOConverterTest {

    private static final long TEMPLATE_ID = 11L;
    private static final long CATEGORY_ID = 3L;
    private static final long CREATED_AT = 1700000000000L;
    private static final long UPDATED_AT = 1700000001000L;
    private static final int VERSION = 0;

    @Test
    void shouldReturnNullWhenInputIsNull() {
        // Arrange
        AttributeTemplatePO nullPo = null;
        AttributeTemplate nullDomain = null;

        // Act
        AttributeTemplate domain = AttributeTemplatePOConverter.INSTANCE.toDomain(nullPo);
        AttributeTemplatePO po = AttributeTemplatePOConverter.INSTANCE.toPO(nullDomain);

        // Assert
        assertNull(domain);
        assertNull(po);
    }

    @Test
    void shouldRoundTripTemplateWithOptionsJsonAndBooleanFlags() {
        // Arrange
        AttributeTemplate source = new AttributeTemplate();
        source.setId(TEMPLATE_ID);
        source.setCategoryId(CATEGORY_ID);
        source.setName("颜色");
        source.setOptions(List.of("白色", "黑色"));
        source.setSkuDimension(Boolean.TRUE);
        source.setRequired(Boolean.FALSE);
        source.setCreatedAt(CREATED_AT);
        source.setUpdatedAt(UPDATED_AT);
        source.setVersion(VERSION);

        // Act
        AttributeTemplatePO po = AttributeTemplatePOConverter.INSTANCE.toPO(source);
        AttributeTemplate target = AttributeTemplatePOConverter.INSTANCE.toDomain(po);

        // Assert
        assertNotNull(po);
        assertEquals(TEMPLATE_ID, po.getId());
        assertEquals(CATEGORY_ID, po.getCategoryId());
        assertEquals("颜色", po.getName());
        assertEquals("[\"白色\",\"黑色\"]", po.getOptions());
        assertEquals(1, po.getSkuDimension());
        assertEquals(0, po.getRequiredFlag());

        assertNotNull(target);
        assertEquals(source, target);
        assertTrue(target.getSkuDimension());
        assertFalse(target.getRequired());
        assertEquals(List.of("白色", "黑色"), target.getOptions());
    }

    @Test
    void shouldHandleNullAndBlankOptionsAndNullFlags() {
        // Arrange
        AttributeTemplate domain = new AttributeTemplate();
        domain.setId(TEMPLATE_ID);
        domain.setCategoryId(CATEGORY_ID);
        domain.setName("面料");

        AttributeTemplatePO blankOptionsPo = new AttributeTemplatePO();
        blankOptionsPo.setId(TEMPLATE_ID);
        blankOptionsPo.setOptions("  ");

        // Act
        AttributeTemplatePO po = AttributeTemplatePOConverter.INSTANCE.toPO(domain);
        AttributeTemplate fromNullPo = AttributeTemplatePOConverter.INSTANCE.toDomain(po);
        AttributeTemplate fromBlankPo = AttributeTemplatePOConverter.INSTANCE.toDomain(blankOptionsPo);

        // Assert
        assertNotNull(po);
        assertNull(po.getOptions());
        assertNull(po.getSkuDimension());
        assertNull(po.getRequiredFlag());

        assertNotNull(fromNullPo);
        assertNull(fromNullPo.getOptions());
        assertNull(fromNullPo.getSkuDimension());
        assertNull(fromNullPo.getRequired());

        assertNotNull(fromBlankPo);
        assertNotNull(fromBlankPo.getOptions());
        assertTrue(fromBlankPo.getOptions().isEmpty());
    }

    @Test
    void shouldThrowInternalErrorWhenOptionsJsonIsMalformed() {
        // Arrange
        AttributeTemplatePO po = new AttributeTemplatePO();
        po.setId(TEMPLATE_ID);
        po.setOptions("{not-a-json-array");

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> AttributeTemplatePOConverter.INSTANCE.toDomain(po));

        // Assert
        assertEquals(ProductServiceErrorCode.INTERNAL_ERROR.getCode(), ex.getCode());
    }
}
